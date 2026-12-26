package com.elcrack.shop.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.elcrack.shop.identity.adapter.out.security.SecurityProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitFilterTest {

    private final RateLimitFilter filter = new RateLimitFilter(new SecurityProperties("i", "a",
            Duration.ofMinutes(1), Duration.ofDays(1), true, false, 2, 3));

    @Test
    void limitsCredentialsPerIpWithoutAffectingOthers() throws Exception {
        assertThat(call("POST", "/api/v1/auth/login", "10.0.0.1").getStatus()).isEqualTo(200);
        assertThat(call("POST", "/api/v1/auth/register", "10.0.0.1").getStatus()).isEqualTo(200);

        MockHttpServletResponse blocked = call("POST", "/api/v1/auth/login", "10.0.0.1");
        assertThat(blocked.getStatus()).isEqualTo(429);
        assertThat(Integer.parseInt(blocked.getHeader("Retry-After"))).isPositive();
        assertThat(blocked.getContentAsString()).contains("RATE_LIMITED");

        assertThat(call("POST", "/api/v1/auth/login", "10.0.0.2").getStatus()).isEqualTo(200);
        assertThat(call("GET", "/api/v1/auth/me", "10.0.0.1").getStatus()).isEqualTo(200);
        assertThat(call("POST", "/api/v1/auth/refresh", "10.0.0.1").getStatus()).isEqualTo(200);
    }

    private MockHttpServletResponse call(String method, String path, String ip) throws Exception {
        var request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr(ip);
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
