package com.elcrack.shop.identity.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Registro de un refresh token. Solo guarda su hash.
 * Todos los tokens nacidos de un mismo login comparten {@code familyId}.
 *
 * @param consumedAt primer uso del token, o null si no se ha usado
 */
public record RefreshToken(UUID id, UUID userId, UUID familyId, String tokenHash, Instant expiresAt,
                           Instant consumedAt) {

    /**
     * Si una recarga interrumpe la respuesta, el navegador conserva el token anterior y lo repite enseguida.
     * Dentro de este margen es un reintento; después se trata como robo.
     */
    public static final Duration RETRY_WINDOW = Duration.ofSeconds(10);

    public static RefreshToken issue(UUID userId, UUID familyId, String tokenHash, Instant expiresAt) {
        return new RefreshToken(UUID.randomUUID(), userId, familyId, tokenHash, expiresAt, null);
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isReplayed(Instant now) {
        return consumedAt != null && now.isAfter(consumedAt.plus(RETRY_WINDOW));
    }
}
