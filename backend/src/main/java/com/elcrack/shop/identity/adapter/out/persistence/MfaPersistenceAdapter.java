package com.elcrack.shop.identity.adapter.out.persistence;

import com.elcrack.shop.identity.application.port.out.MfaRepository;
import com.elcrack.shop.identity.domain.MfaCredential;
import com.elcrack.shop.shared.adapter.crypto.FieldCipher;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class MfaPersistenceAdapter implements MfaRepository {

    private final JdbcClient jdbc;
    private final FieldCipher cipher;

    MfaPersistenceAdapter(JdbcClient jdbc, FieldCipher cipher) {
        this.jdbc = jdbc;
        this.cipher = cipher;
    }

    @Override
    public Optional<MfaCredential> find(UUID userId) {
        return jdbc.sql("SELECT secret_cipher, confirmed FROM mfa_credentials WHERE user_id = ?").param(userId)
                .query((rs, row) -> new MfaCredential(userId, cipher.decrypt(rs.getString("secret_cipher")),
                        rs.getBoolean("confirmed")))
                .optional();
    }

    @Override
    public void savePending(UUID userId, String secret) {
        jdbc.sql("""
                INSERT INTO mfa_credentials (user_id, secret_cipher) VALUES (?, ?)
                ON CONFLICT (user_id) DO UPDATE SET secret_cipher = EXCLUDED.secret_cipher, last_used_step = 0
                WHERE NOT mfa_credentials.confirmed""")
                .params(userId, cipher.encrypt(secret)).update();
    }

    @Override
    public boolean useStep(UUID userId, long step) {
        return jdbc.sql("UPDATE mfa_credentials SET last_used_step = ? WHERE user_id = ? AND last_used_step < ?")
                .params(step, userId, step).update() == 1;
    }

    @Override
    public void activate(UUID userId, List<String> recoveryCodeHashes) {
        jdbc.sql("UPDATE mfa_credentials SET confirmed = true WHERE user_id = ?").param(userId).update();
        for (String hash : recoveryCodeHashes) {
            jdbc.sql("INSERT INTO mfa_recovery_codes (user_id, code_hash) VALUES (?, ?)")
                    .params(userId, hash).update();
        }
    }

    @Override
    public boolean useRecoveryCode(UUID userId, String codeHash) {
        return jdbc.sql("DELETE FROM mfa_recovery_codes WHERE user_id = ? AND code_hash = ?")
                .params(userId, codeHash).update() == 1;
    }

    @Override
    public int countRecoveryCodes(UUID userId) {
        return jdbc.sql("SELECT count(*) FROM mfa_recovery_codes WHERE user_id = ?").param(userId)
                .query(Integer.class).single();
    }

    @Override
    public void delete(UUID userId) {
        jdbc.sql("DELETE FROM mfa_credentials WHERE user_id = ?").param(userId).update();
    }
}
