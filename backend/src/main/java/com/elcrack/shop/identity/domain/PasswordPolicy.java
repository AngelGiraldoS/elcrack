package com.elcrack.shop.identity.domain;

import com.elcrack.shop.shared.domain.DomainException;
import java.util.Locale;

/** Política alineada con NIST 800-63B: importa la longitud, no exigir símbolos arbitrarios. */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 128;

    private PasswordPolicy() {
    }

    public static void validate(String password, Email email) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            throw weak("La contraseña debe tener entre " + MIN_LENGTH + " y " + MAX_LENGTH + " caracteres");
        }
        if (password.chars().distinct().count() < 5) {
            throw weak("La contraseña es demasiado repetitiva");
        }
        String localPart = email.value().substring(0, email.value().indexOf('@'));
        if (localPart.length() >= 4 && password.toLowerCase(Locale.ROOT).contains(localPart)) {
            throw weak("La contraseña no puede contener tu correo");
        }
    }

    private static DomainException weak(String message) {
        return DomainException.invalid("WEAK_PASSWORD", message);
    }
}
