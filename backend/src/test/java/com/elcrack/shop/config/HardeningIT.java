package com.elcrack.shop.config;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elcrack.shop.IntegrationTest;
import org.junit.jupiter.api.Test;

class HardeningIT extends IntegrationTest {

    @Test
    void sendsSecurityHeaders() throws Exception {
        mvc.perform(get("/api/v1/products").secure(true))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().exists("Strict-Transport-Security"))
                .andExpect(header().exists("X-Request-Id"));
    }

    @Test
    void exposesOnlyWhatIsNeeded() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components").doesNotExist());
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.servers[0].url").value("/"))
                .andExpect(jsonPath("$.paths['/api/v1/orders'].post").exists());
    }

    @Test
    void doesNotAllowForeignOrigins() throws Exception {
        mvc.perform(get("/api/v1/products").header("Origin", "https://malo.example"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
