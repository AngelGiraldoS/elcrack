package com.elcrack.shop.identity.adapter.out.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.security")
public record SecurityProperties(@NotBlank String issuer, @NotBlank String audience,
                                 @NotNull Duration accessTokenTtl, @NotNull Duration refreshTokenTtl,
                                 boolean cookieSecure, boolean breachedPasswordCheck,
                                 @Positive int authRequestsPerMinute, @Positive int apiRequestsPerMinute) {
}
