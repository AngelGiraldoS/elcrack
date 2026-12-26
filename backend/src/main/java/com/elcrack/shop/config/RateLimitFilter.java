package com.elcrack.shop.config;

import com.elcrack.shop.identity.adapter.out.security.SecurityProperties;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Token bucket por IP; los endpoints que reciben contraseñas o códigos tienen un cupo menor que el resto.
 * Refresh queda fuera: su token no es adivinable y, si agotara ese cupo, recargar varias veces cerraría la sesión.
 */
class RateLimitFilter extends OncePerRequestFilter {

    private static final Set<String> CREDENTIAL_PATHS = Set.of("/api/v1/auth/login", "/api/v1/auth/login/mfa",
            "/api/v1/auth/register", "/api/v1/auth/password/forgot", "/api/v1/auth/password/reset",
            "/api/v1/auth/mfa/setup", "/api/v1/auth/mfa/confirm", "/api/v1/auth/mfa/disable");

    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
            .maximumSize(100_000).expireAfterAccess(Duration.ofMinutes(5)).build();
    private final int authLimit;
    private final int apiLimit;

    RateLimitFilter(SecurityProperties properties) {
        this.authLimit = properties.authRequestsPerMinute();
        this.apiLimit = properties.apiRequestsPerMinute();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean auth = "POST".equals(request.getMethod()) && CREDENTIAL_PATHS.contains(request.getRequestURI());
        int limit = auth ? authLimit : apiLimit;
        Bucket bucket = buckets.get((auth ? "auth:" : "api:") + request.getRemoteAddr(), key -> Bucket.builder()
                .addLimit(l -> l.capacity(limit).refillGreedy(limit, Duration.ofMinutes(1))).build());

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (probe.isConsumed()) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader("Retry-After",
                String.valueOf(TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1));
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("""
                {"title":"Too Many Requests","status":429,"code":"RATE_LIMITED",\
                "detail":"Demasiados intentos; espera un momento"}""");
    }
}
