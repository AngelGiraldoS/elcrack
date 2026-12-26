package com.elcrack.shop.identity.application;

import com.elcrack.shop.identity.application.port.out.BreachedPasswordChecker;
import com.elcrack.shop.identity.domain.Email;
import com.elcrack.shop.identity.domain.PasswordPolicy;
import com.elcrack.shop.shared.domain.DomainException;
import org.springframework.stereotype.Component;

/** Reglas comunes a toda contraseña nueva: al registrarse y al restablecerla. */
@Component
public class NewPasswordCheck {

    private final BreachedPasswordChecker breachedPasswords;

    public NewPasswordCheck(BreachedPasswordChecker breachedPasswords) {
        this.breachedPasswords = breachedPasswords;
    }

    public void validate(String password, Email email) {
        PasswordPolicy.validate(password, email);
        if (breachedPasswords.isBreached(password)) {
            throw DomainException.invalid("BREACHED_PASSWORD",
                    "Esta contraseña apareció en una filtración pública; elige otra");
        }
    }
}
