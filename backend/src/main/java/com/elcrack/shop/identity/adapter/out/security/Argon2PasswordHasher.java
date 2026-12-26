package com.elcrack.shop.identity.adapter.out.security;

import com.elcrack.shop.identity.application.port.out.PasswordHasher;
import java.util.UUID;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Component;

/** Argon2id con los parámetros mínimos de OWASP: 19 MiB, 2 iteraciones, 1 hilo. */
@Component
class Argon2PasswordHasher implements PasswordHasher {

    private final Argon2PasswordEncoder encoder = new Argon2PasswordEncoder(16, 32, 1, 19 * 1024, 2);
    private final String decoyHash = encoder.encode(UUID.randomUUID().toString());

    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String hash) {
        return encoder.matches(rawPassword, hash);
    }

    @Override
    public void simulateVerification(String rawPassword) {
        encoder.matches(rawPassword, decoyHash);
    }
}
