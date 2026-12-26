package com.elcrack.shop.identity.adapter.out.persistence;

import com.elcrack.shop.identity.application.port.out.OneTimeTokenRepository;
import com.elcrack.shop.identity.domain.OneTimeToken;
import com.elcrack.shop.identity.domain.OneTimeToken.Purpose;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class OneTimeTokenAdapter implements OneTimeTokenRepository {

    private final JdbcClient jdbc;

    OneTimeTokenAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(OneTimeToken token) {
        jdbc.sql("""
                INSERT INTO one_time_tokens (id, user_id, purpose, token_hash, created_at, expires_at)
                VALUES (?, ?, ?, ?, ?, ?)""")
                .params(token.id(), token.userId(), token.purpose().name(), token.tokenHash(),
                        utc(token.createdAt()), utc(token.expiresAt()))
                .update();
    }

    @Override
    public Optional<OneTimeToken> find(String tokenHash, Purpose purpose) {
        return jdbc.sql("""
                SELECT id, user_id, created_at, expires_at
                FROM one_time_tokens WHERE token_hash = ? AND purpose = ?""")
                .params(tokenHash, purpose.name())
                .query((rs, row) -> new OneTimeToken(rs.getObject("id", UUID.class),
                        rs.getObject("user_id", UUID.class), purpose, tokenHash,
                        rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                        rs.getObject("expires_at", OffsetDateTime.class).toInstant()))
                .optional();
    }

    @Override
    public boolean existsSince(UUID userId, Purpose purpose, Instant since) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM one_time_tokens
                               WHERE user_id = ? AND purpose = ? AND created_at > ?)""")
                .params(userId, purpose.name(), utc(since)).query(Boolean.class).single();
    }

    @Override
    public boolean delete(UUID tokenId) {
        return jdbc.sql("DELETE FROM one_time_tokens WHERE id = ?").param(tokenId).update() == 1;
    }

    @Override
    public void deleteAll(UUID userId, Purpose purpose) {
        jdbc.sql("DELETE FROM one_time_tokens WHERE user_id = ? AND purpose = ?")
                .params(userId, purpose.name()).update();
    }

    @Override
    public int deleteExpired(Instant now) {
        return jdbc.sql("DELETE FROM one_time_tokens WHERE expires_at < ?").param(utc(now)).update();
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
