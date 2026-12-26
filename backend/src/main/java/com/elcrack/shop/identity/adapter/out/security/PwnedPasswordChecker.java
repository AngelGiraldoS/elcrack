package com.elcrack.shop.identity.adapter.out.security;

import com.elcrack.shop.identity.application.port.out.BreachedPasswordChecker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.web.authentication.password.HaveIBeenPwnedRestApiPasswordChecker;
import org.springframework.stereotype.Component;

/**
 * Consulta Have I Been Pwned por k-anonimato: solo salen cinco caracteres del hash, nunca la contraseña.
 * Es opcional para que la aplicación funcione sin Internet.
 */
@Component
class PwnedPasswordChecker implements BreachedPasswordChecker {

    private final boolean enabled;
    private final CompromisedPasswordChecker checker;

    @Autowired
    PwnedPasswordChecker(SecurityProperties properties) {
        this(properties.breachedPasswordCheck(), new HaveIBeenPwnedRestApiPasswordChecker());
    }

    PwnedPasswordChecker(boolean enabled, CompromisedPasswordChecker checker) {
        this.enabled = enabled;
        this.checker = checker;
    }

    @Override
    public boolean isBreached(String rawPassword) {
        return enabled && checker.check(rawPassword).isCompromised();
    }
}
