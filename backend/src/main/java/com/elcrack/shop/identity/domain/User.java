package com.elcrack.shop.identity.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public final class User {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final UUID id;
    private final Email email;
    private final String fullName;
    private String passwordHash;
    private final Role role;
    private int failedAttempts;
    private Instant lockedUntil;

    public User(UUID id, Email email, String fullName, String passwordHash, Role role,
                int failedAttempts, Instant lockedUntil) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
    }

    public static User create(Email email, String fullName, String passwordHash, Role role) {
        return new User(UUID.randomUUID(), email, fullName.strip(), passwordHash, role, 0, null);
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /** @return true si este fallo provocó el bloqueo */
    public boolean registerFailedLogin(Instant now) {
        failedAttempts++;
        if (failedAttempts < MAX_FAILED_ATTEMPTS) {
            return false;
        }
        failedAttempts = 0;
        lockedUntil = now.plus(LOCK_DURATION);
        return true;
    }

    /** Quien controla el correo recupera el acceso: también termina el bloqueo por intentos. */
    public void changePassword(String newHash) {
        passwordHash = newHash;
        registerSuccessfulLogin();
    }

    public void registerSuccessfulLogin() {
        failedAttempts = 0;
        lockedUntil = null;
    }

    public UUID id() {
        return id;
    }

    public Email email() {
        return email;
    }

    public String fullName() {
        return fullName;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public Role role() {
        return role;
    }

    public int failedAttempts() {
        return failedAttempts;
    }

    public Instant lockedUntil() {
        return lockedUntil;
    }
}
