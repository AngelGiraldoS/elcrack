package com.elcrack.shop.identity.application.port.out;

public interface PasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String hash);

    /** Consume el mismo tiempo que una verificación real para no revelar si la cuenta existe. */
    void simulateVerification(String rawPassword);
}
