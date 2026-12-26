package com.elcrack.shop;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Un PostgreSQL real y un contexto compartidos por todas las pruebas de integración. */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTest {

    protected static final String ADMIN_EMAIL = "admin@example.com";
    protected static final String PASSWORD = UUID.randomUUID().toString();

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcClient jdbc;

    @MockitoBean
    protected JavaMailSender mail;

    /** Las claves nacen en cada ejecución: no existe material criptográfico en el repositorio. */
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(256);
        KeyPair pair = generator.generateKeyPair();
        String privateKey = Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded());
        String publicKey = Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());
        String encryption = randomKey();
        String blindIndex = randomKey();

        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.flyway.user", POSTGRES::getUsername);
        registry.add("spring.flyway.password", POSTGRES::getPassword);
        registry.add("app.keys.jwt-private", () -> privateKey);
        registry.add("app.keys.jwt-public", () -> publicKey);
        registry.add("app.keys.encryption", () -> encryption);
        registry.add("app.keys.blind-index", () -> blindIndex);
        registry.add("app.bootstrap.admin-email", () -> ADMIN_EMAIL);
        registry.add("app.bootstrap.admin-password", () -> PASSWORD);
        registry.add("app.security.auth-requests-per-minute", () -> 100_000);
        registry.add("app.security.api-requests-per-minute", () -> 100_000);
        registry.add("springdoc.api-docs.enabled", () -> true);
    }

    protected static String uniqueEmail() {
        return "u" + UUID.randomUUID().toString().substring(0, 13) + "@example.com";
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    protected void register(String email) throws Exception {
        mvc.perform(json(post("/api/v1/auth/register"), """
                {"email":"%s","fullName":"Ana Pérez","password":"%s"}""".formatted(email, PASSWORD)))
                .andExpect(status().isCreated());
    }

    protected MvcResult login(String email) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/login"), """
                {"email":"%s","password":"%s"}""".formatted(email, PASSWORD)))
                .andExpect(status().isOk()).andReturn();
    }

    protected String customerToken() throws Exception {
        String email = uniqueEmail();
        register(email);
        return bearer(login(email));
    }

    protected String adminToken() throws Exception {
        return bearer(login(ADMIN_EMAIL));
    }

    protected static String bearer(MvcResult result) throws Exception {
        return "Bearer " + JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    protected String createPhysical(String admin, String name, String category, String price, int stock)
            throws Exception {
        MvcResult result = mvc.perform(json(post("/api/v1/products"), """
                {"type":"PHYSICAL","name":"%s","category":"%s","price":%s,"stock":%d,"weightGrams":100}"""
                .formatted(name, category, price, stock)).header("Authorization", admin))
                .andExpect(status().isCreated()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    private static String randomKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }
}
