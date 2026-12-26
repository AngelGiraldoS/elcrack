package com.elcrack.shop.identity.adapter.out.persistence;

import com.elcrack.shop.identity.application.port.out.RefreshTokenRepository;
import com.elcrack.shop.identity.domain.RefreshToken;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Usa SQL directo: el consumo atómico de un token es un UPDATE condicional, no un ciclo de vida de entidad. */
@Repository
class RefreshTokenAdapter implements RefreshTokenRepository {

    private final JdbcClient jdbc;

    RefreshTokenAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(RefreshToken token) {
        jdbc.sql("""
                INSERT INTO refresh_tokens (id, user_id, family_id, token_hash, expires_at, consumed_at)
                VALUES (?, ?, ?, ?, ?, ?)""")
                .params(token.id(), token.userId(), token.familyId(), token.tokenHash(),
                        utc(token.expiresAt()), token.consumedAt() == null ? null : utc(token.consumedAt()))
                .update();
    }

    @Override
    public Optional<RefreshToken> findByHash(String tokenHash) {
        return jdbc.sql("""
                SELECT id, user_id, family_id, token_hash, expires_at, consumed_at
                FROM refresh_tokens WHERE token_hash = ?""")
                .param(tokenHash)
                .query((rs, row) -> new RefreshToken(rs.getObject("id", UUID.class),
                        rs.getObject("user_id", UUID.class), rs.getObject("family_id", UUID.class),
                        rs.getString("token_hash"), rs.getObject("expires_at", OffsetDateTime.class).toInstant(),
                        instant(rs.getObject("consumed_at", OffsetDateTime.class))))
                .optional();
    }

    @Override
    public boolean consume(UUID tokenId, Instant now) {
        return jdbc.sql("UPDATE refresh_tokens SET consumed_at = COALESCE(consumed_at, ?) WHERE id = ?")
                .params(utc(now), tokenId).update() == 1;
    }

    @Override
    public void deleteFamily(UUID familyId) {
        jdbc.sql("DELETE FROM refresh_tokens WHERE family_id = ?").param(familyId).update();
    }

    @Override
    public void deleteByUser(UUID userId) {
        jdbc.sql("DELETE FROM refresh_tokens WHERE user_id = ?").param(userId).update();
    }

    @Override
    public int deleteExpired(Instant now) {
        return jdbc.sql("DELETE FROM refresh_tokens WHERE expires_at < ?").param(utc(now)).update();
    }

    private static Instant instant(OffsetDateTime value) {
        return value == null ? null : value.toInstant();
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
