package com.elcrack.shop.identity.application.port.out;

import com.elcrack.shop.identity.domain.OneTimeToken;
import com.elcrack.shop.identity.domain.OneTimeToken.Purpose;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OneTimeTokenRepository {

    void save(OneTimeToken token);

    Optional<OneTimeToken> find(String tokenHash, Purpose purpose);

    boolean existsSince(UUID userId, Purpose purpose, Instant since);

    /** Devuelve false si otra petición ya lo usó. */
    boolean delete(UUID tokenId);

    void deleteAll(UUID userId, Purpose purpose);

    int deleteExpired(Instant now);
}
