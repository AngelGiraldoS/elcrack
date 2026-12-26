package com.elcrack.shop.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elcrack.shop.IntegrationTest;
import com.elcrack.shop.identity.application.port.out.RefreshTokenRepository;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class AuthIT extends IntegrationTest {

    private static final String ISSUER = "https://elcrack.test";
    private static final String AUDIENCE = "elcrack-web";

    @Autowired
    private JwtEncoder encoder;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private RefreshTokenRepository refreshTokens;

    @Test
    void registersLogsInAndReadsProfile() throws Exception {
        String email = uniqueEmail();
        register(email);
        mvc.perform(json(post("/api/v1/auth/login"), credentials(email.toUpperCase(), PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(cookie().httpOnly("refresh_token", true))
                .andExpect(cookie().secure("refresh_token", true))
                .andExpect(header().string("Set-Cookie", containsString("SameSite=Strict")));
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(login(email))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void personalDataIsEncryptedAtRest() throws Exception {
        String email = uniqueEmail();
        register(email);
        List<String> rows = jdbc.sql("SELECT u::text FROM users u").query(String.class).list();
        assertThat(rows).isNotEmpty().allSatisfy(row -> assertThat(row)
                .doesNotContain(email, "Ana Pérez", PASSWORD).contains("v1:", "$argon2id$"));
    }

    @Test
    void rejectsDuplicateEmailIgnoringCase() throws Exception {
        String email = uniqueEmail();
        register(email);
        mvc.perform(json(post("/api/v1/auth/register"), registration(email.toUpperCase(), PASSWORD, "")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    void rejectsMassAssignmentAndInvalidInput() throws Exception {
        String email = uniqueEmail();
        mvc.perform(json(post("/api/v1/auth/register"), registration(email, PASSWORD, ",\"role\":\"ADMIN\"")))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/v1/auth/login"), credentials(email, PASSWORD)))
                .andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/v1/auth/register"), registration("", PASSWORD, "")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists());
        mvc.perform(json(post("/api/v1/auth/register"), registration(email, "corta", "")))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("WEAK_PASSWORD"));
    }

    @Test
    void unknownUserAndWrongPasswordLookIdentical() throws Exception {
        String email = uniqueEmail();
        register(email);
        String wrong = rejectedBody(credentials(email, "incorrecta-123"));
        String unknown = rejectedBody(credentials(uniqueEmail(), "incorrecta-123"));
        assertThat(wrong).isEqualTo(unknown).contains("BAD_CREDENTIALS");
    }

    @Test
    void locksTheAccountAfterFiveFailures() throws Exception {
        String email = uniqueEmail();
        register(email);
        for (int i = 0; i < 5; i++) {
            rejectedBody(credentials(email, "incorrecta-123"));
        }
        rejectedBody(credentials(email, PASSWORD));
    }

    @Test
    void rotatesTheSessionAndRevokesTheFamilyOnReuse() throws Exception {
        String email = uniqueEmail();
        register(email);
        Cookie first = login(email).getResponse().getCookie("refresh_token");
        Cookie second = mvc.perform(withCsrf(post("/api/v1/auth/refresh"), first))
                .andExpect(status().isOk()).andReturn().getResponse().getCookie("refresh_token");
        assertThat(second.getValue()).isNotEqualTo(first.getValue());

        // Una recarga que interrumpe la respuesta repite el token anterior: la sesión continúa.
        mvc.perform(withCsrf(post("/api/v1/auth/refresh"), first)).andExpect(status().isOk());

        jdbc.sql("UPDATE refresh_tokens SET consumed_at = consumed_at - interval '11 seconds'").update();
        mvc.perform(withCsrf(post("/api/v1/auth/refresh"), first)).andExpect(status().isUnauthorized());
        mvc.perform(withCsrf(post("/api/v1/auth/refresh"), second)).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshAndLogoutRequireCsrf() throws Exception {
        String email = uniqueEmail();
        register(email);
        Cookie session = login(email).getResponse().getCookie("refresh_token");
        mvc.perform(post("/api/v1/auth/refresh").cookie(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/logout").cookie(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/refresh").cookie(csrfCookie())).andExpect(status().isForbidden());
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        String email = uniqueEmail();
        register(email);
        Cookie session = login(email).getResponse().getCookie("refresh_token");
        mvc.perform(withCsrf(post("/api/v1/auth/logout"), session))
                .andExpect(status().isNoContent()).andExpect(cookie().maxAge("refresh_token", 0));
        mvc.perform(withCsrf(post("/api/v1/auth/refresh"), session)).andExpect(status().isUnauthorized());

        Cookie csrf = csrfCookie();
        mvc.perform(post("/api/v1/auth/logout").cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue()))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/refresh").cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue()))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("NO_SESSION"));
    }

    @Test
    void rejectsForgedTokens() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
        expectRejected("no-es-un-jwt");

        // Confusión de algoritmo: firmado con HMAC en lugar de ES256.
        SignedJWT hmac = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), new JWTClaimsSet.Builder()
                .subject(UUID.randomUUID().toString()).issuer(ISSUER).audience(AUDIENCE)
                .claim("roles", List.of("ADMIN")).expirationTime(Date.from(Instant.now().plusSeconds(60))).build());
        hmac.sign(new MACSigner(new byte[32]));
        expectRejected(hmac.serialize());

        expectRejected(signed("https://otro.test", AUDIENCE, Instant.now().plusSeconds(60)));
        expectRejected(signed(ISSUER, "otra-app", Instant.now().plusSeconds(60)));
        expectRejected(signed(ISSUER, AUDIENCE, Instant.now().minusSeconds(120)));
    }

    @Test
    void validTokenOfADeletedUserFindsNothing() throws Exception {
        String token = signed(ISSUER, AUDIENCE, Instant.now().plusSeconds(60));
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void purgesExpiredTokens() throws Exception {
        String email = uniqueEmail();
        register(email);
        login(email);
        assertThat(refreshTokens.deleteExpired(Instant.now())).isZero();
        assertThat(refreshTokens.deleteExpired(Instant.now().plus(Duration.ofDays(8)))).isPositive();
    }

    private String signed(String issuer, String audience, Instant expiresAt) {
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.ES256).build(),
                JwtClaimsSet.builder().subject(UUID.randomUUID().toString()).issuer(issuer)
                        .audience(List.of(audience)).issuedAt(expiresAt.minusSeconds(600)).expiresAt(expiresAt)
                        .claim("roles", List.of("CUSTOMER")).build())).getTokenValue();
    }

    private void expectRejected(String token) throws Exception {
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    private Cookie csrfCookie() throws Exception {
        return mvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie("XSRF-TOKEN");
    }

    private MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request, Cookie session)
            throws Exception {
        Cookie csrf = csrfCookie();
        return request.cookie(csrf, session).header("X-XSRF-TOKEN", csrf.getValue());
    }

    private String rejectedBody(String credentials) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/login"), credentials))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
    }

    private static String credentials(String email, String password) {
        return "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
    }

    private static String registration(String email, String password, String extra) {
        return "{\"email\":\"%s\",\"fullName\":\"Ana\",\"password\":\"%s\"%s}".formatted(email, password, extra);
    }
}
