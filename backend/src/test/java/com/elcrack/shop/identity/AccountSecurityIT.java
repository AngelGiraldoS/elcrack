package com.elcrack.shop.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elcrack.shop.IntegrationTest;
import com.elcrack.shop.identity.adapter.out.security.TestTotp;
import com.elcrack.shop.identity.application.port.out.OneTimeTokenRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.test.web.servlet.ResultActions;

/** Recuperación de contraseña y segundo factor, de la petición a la base. */
class AccountSecurityIT extends IntegrationTest {

    private static final String AUTH = "/api/v1/auth";
    private static final String NEW_PASSWORD = UUID.randomUUID().toString();

    @Autowired
    private OneTimeTokenRepository oneTimeTokens;

    private String email;

    @BeforeEach
    void createAccount() throws Exception {
        email = uniqueEmail();
        register(email);
    }

    @Test
    void resetsThePasswordOnceAndClosesEverySession() throws Exception {
        Cookie session = login(email).getResponse().getCookie("refresh_token");
        String link = requestLink();
        assertThat(jdbc.sql("SELECT t::text FROM one_time_tokens t").query(String.class).list())
                .isNotEmpty().allSatisfy(row -> assertThat(row).doesNotContain(link));

        // Una contraseña débil no gasta el enlace.
        reset(link, "corta").andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("WEAK_PASSWORD"));
        reset(link, NEW_PASSWORD).andExpect(status().isNoContent());
        reset(link, PASSWORD).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("INVALID_RESET_LINK"));

        loginWith(PASSWORD).andExpect(status().isUnauthorized());
        loginWith(NEW_PASSWORD).andExpect(status().isOk());
        Cookie csrf = mvc.perform(get(AUTH + "/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        mvc.perform(post(AUTH + "/refresh").cookie(csrf, session).header("X-XSRF-TOKEN", csrf.getValue()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aResetAlsoEndsTheLockout() throws Exception {
        for (int i = 0; i < 5; i++) {
            loginWith("incorrecta-123").andExpect(status().isUnauthorized());
        }
        reset(requestLink(), NEW_PASSWORD).andExpect(status().isNoContent());
        loginWith(NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void doesNotRevealWhetherTheAccountExists() throws Exception {
        forgot(uniqueEmail()).andExpect(status().isAccepted());
        verify(mail, after(500).never()).send(any(SimpleMailMessage.class));
        forgot("no-es-un-correo").andExpect(status().isUnprocessableContent());
    }

    @Test
    void doesNotFloodAMailbox() throws Exception {
        requestLink();
        forgot(email).andExpect(status().isAccepted());
        verify(mail, after(500).times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    void rejectsExpiredAndForgedLinks() throws Exception {
        String link = requestLink();
        jdbc.sql("UPDATE one_time_tokens SET expires_at = now() - interval '1 second'").update();
        reset(link, NEW_PASSWORD).andExpect(status().isUnprocessableContent());
        reset("inventado", NEW_PASSWORD).andExpect(status().isUnprocessableContent());
        assertThat(oneTimeTokens.deleteExpired(Instant.now().plus(Duration.ofHours(1)))).isPositive();
    }

    @Test
    void aMailFailureDoesNotUndoTheChange() throws Exception {
        String link = requestLink();
        willThrow(new MailSendException("caído")).given(mail).send(any(SimpleMailMessage.class));
        reset(link, NEW_PASSWORD).andExpect(status().isNoContent());
        loginWith(NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void secondFactorIsRequiredOnceConfirmed() throws Exception {
        String bearer = bearer(login(email));
        String secret = startEnrollment(bearer);
        assertThat(jdbc.sql("SELECT m::text FROM mfa_credentials m").query(String.class).list())
                .isNotEmpty().allSatisfy(row -> assertThat(row).doesNotContain(secret).contains("v1:"));
        // Sin confirmar no protege ni estorba el ingreso.
        loginWith(PASSWORD).andExpect(jsonPath("$.accessToken").exists());

        List<String> recovery = confirm(bearer, secret);
        assertThat(recovery).hasSize(10).doesNotHaveDuplicates();
        authorized(bearer, "/mfa/setup", "{\"password\":\"%s\"}".formatted(PASSWORD))
                .andExpect(status().isConflict());

        loginWith(PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(cookie().doesNotExist("refresh_token"));

        // El código usado al confirmar no vuelve a servir.
        completeLogin(challenge(PASSWORD), TestTotp.currentCode(secret)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CODE"));
        forgetUsedCodes();
        String challenge = challenge(PASSWORD);
        completeLogin(challenge, TestTotp.currentCode(secret)).andExpect(status().isOk())
                .andExpect(cookie().httpOnly("refresh_token", true)).andExpect(jsonPath("$.accessToken").exists());
        completeLogin(challenge, recovery.get(1)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("MFA_EXPIRED"));
    }

    @Test
    void recoveryCodesWorkOnceAndTolerateTyping() throws Exception {
        String bearer = bearer(login(email));
        String code = confirm(bearer, startEnrollment(bearer)).getFirst();
        completeLogin(challenge(PASSWORD), code.toLowerCase().replace('-', ' ')).andExpect(status().isOk());
        completeLogin(challenge(PASSWORD), code).andExpect(status().isUnauthorized());
        mvc.perform(get(AUTH + "/mfa").header("Authorization", bearer))
                .andExpect(jsonPath("$.enabled").value(true)).andExpect(jsonPath("$.recoveryCodesLeft").value(9));
    }

    @Test
    void aPasswordResetKeepsTheSecondFactor() throws Exception {
        String bearer = bearer(login(email));
        confirm(bearer, startEnrollment(bearer));
        String oldChallenge = challenge(PASSWORD);
        String link = requestLink();
        reset(link, NEW_PASSWORD).andExpect(status().isNoContent());
        loginWith(NEW_PASSWORD).andExpect(jsonPath("$.mfaToken").exists())
                .andExpect(jsonPath("$.accessToken").doesNotExist());
        completeLogin(oldChallenge, "000000").andExpect(jsonPath("$.code").value("MFA_EXPIRED"));
    }

    @Test
    void managingTheSecondFactorNeedsPasswordAndCode() throws Exception {
        String bearer = bearer(login(email));
        mvc.perform(get(AUTH + "/mfa")).andExpect(status().isUnauthorized());
        authorized(bearer, "/mfa/confirm", "{\"code\":\"123456\"}").andExpect(status().isConflict());
        authorized(bearer, "/mfa/setup", "{\"password\":\"incorrecta-123\"}")
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));

        String secret = startEnrollment(bearer);
        authorized(bearer, "/mfa/confirm", "{\"code\":\"no\"}").andExpect(status().isUnprocessableContent());
        List<String> recovery = confirm(bearer, secret);

        disable(bearer, PASSWORD, "no").andExpect(jsonPath("$.code").value("INVALID_CODE"));
        disable(bearer, "incorrecta-123", recovery.getFirst()).andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        disable(bearer, PASSWORD, recovery.getFirst()).andExpect(status().isNoContent());
        loginWith(PASSWORD).andExpect(jsonPath("$.accessToken").exists());
    }

    @Test
    void aStolenSessionCannotGuessThePassword() throws Exception {
        String bearer = bearer(login(email));
        for (int i = 0; i < 5; i++) {
            authorized(bearer, "/mfa/setup", "{\"password\":\"incorrecta-123\"}");
        }
        authorized(bearer, "/mfa/setup", "{\"password\":\"%s\"}".formatted(PASSWORD))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        verify(mail, never()).send(any(SimpleMailMessage.class));
    }

    private String requestLink() throws Exception {
        org.mockito.Mockito.clearInvocations(mail);
        forgot(email).andExpect(status().isAccepted());
        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.captor();
        verify(mail, timeout(5000)).send(sent.capture());
        assertThat(sent.getValue().getTo()).containsExactly(email);
        String text = sent.getValue().getText();
        assertThat(text).contains("http://localhost:8088/restablecer#token=");
        return text.substring(text.indexOf("#token=") + 7).lines().findFirst().orElseThrow();
    }

    private ResultActions forgot(String address) throws Exception {
        return mvc.perform(json(post(AUTH + "/password/forgot"), "{\"email\":\"%s\"}".formatted(address)));
    }

    private ResultActions reset(String link, String password) throws Exception {
        return mvc.perform(json(post(AUTH + "/password/reset"),
                "{\"token\":\"%s\",\"password\":\"%s\"}".formatted(link, password)));
    }

    private ResultActions loginWith(String password) throws Exception {
        return mvc.perform(json(post(AUTH + "/login"),
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
    }

    private String challenge(String password) throws Exception {
        return JsonPath.read(loginWith(password).andReturn().getResponse().getContentAsString(), "$.mfaToken");
    }

    private ResultActions completeLogin(String mfaToken, String code) throws Exception {
        return mvc.perform(json(post(AUTH + "/login/mfa"),
                "{\"mfaToken\":\"%s\",\"code\":\"%s\"}".formatted(mfaToken, code)));
    }

    private ResultActions authorized(String bearer, String path, String body) throws Exception {
        return mvc.perform(json(post(AUTH + path), body).header("Authorization", bearer));
    }

    private String startEnrollment(String bearer) throws Exception {
        return JsonPath.read(authorized(bearer, "/mfa/setup", "{\"password\":\"%s\"}".formatted(PASSWORD))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.secret");
    }

    private List<String> confirm(String bearer, String secret) throws Exception {
        return JsonPath.read(authorized(bearer, "/mfa/confirm",
                "{\"code\":\"%s\"}".formatted(TestTotp.currentCode(secret)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.recoveryCodes");
    }

    private ResultActions disable(String bearer, String password, String code) throws Exception {
        return authorized(bearer, "/mfa/disable",
                "{\"password\":\"%s\",\"code\":\"%s\"}".formatted(password, code));
    }

    private void forgetUsedCodes() {
        jdbc.sql("UPDATE mfa_credentials SET last_used_step = 0").update();
    }
}
