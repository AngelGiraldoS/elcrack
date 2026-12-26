package com.elcrack.shop.identity.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Permiso breve y de un solo uso. Solo guarda el hash del valor que recibe la persona. */
public record OneTimeToken(UUID id, UUID userId, Purpose purpose, String tokenHash, Instant createdAt,
                           Instant expiresAt) {

    public enum Purpose {
        PASSWORD_RESET(Duration.ofMinutes(30)), MFA_CHALLENGE(Duration.ofMinutes(5));

        private final Duration ttl;

        Purpose(Duration ttl) {
            this.ttl = ttl;
        }

        public Duration ttl() {
            return ttl;
        }
    }

    public static OneTimeToken issue(UUID userId, Purpose purpose, String tokenHash, Instant now) {
        return new OneTimeToken(UUID.randomUUID(), userId, purpose, tokenHash, now, now.plus(purpose.ttl()));
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }
}
