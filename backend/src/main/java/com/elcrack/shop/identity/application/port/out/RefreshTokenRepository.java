package com.elcrack.shop.identity.application.port.out;

import com.elcrack.shop.identity.domain.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository {

    void save(RefreshToken token);

    Optional<RefreshToken> findByHash(String tokenHash);

    /** Marca el primer uso y conserva esa fecha en los reintentos. Devuelve false si la sesión ya fue revocada. */
    boolean consume(UUID tokenId, Instant now);

    void deleteFamily(UUID familyId);

    void deleteByUser(UUID userId);

    int deleteExpired(Instant now);
}
