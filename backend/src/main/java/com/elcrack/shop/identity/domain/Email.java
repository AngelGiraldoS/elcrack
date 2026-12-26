package com.elcrack.shop.identity.domain;

import com.elcrack.shop.shared.domain.DomainException;
import java.util.Locale;
import java.util.regex.Pattern;

/** Correo normalizado: la unicidad no depende de mayúsculas ni espacios. */
public record Email(String value) {

    // Cuantificadores acotados: sin retroceso exponencial (ReDoS).
    private static final Pattern FORMAT =
            Pattern.compile("^[a-z0-9._%+-]{1,64}@[a-z0-9-]{1,63}(?:\\.[a-z0-9-]{1,63}){1,8}$");

    public Email {
        value = value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
        if (value.length() > 254 || !FORMAT.matcher(value).matches()) {
            throw DomainException.invalid("INVALID_EMAIL", "El correo no es válido");
        }
    }

    /** No expone el dato personal si el objeto termina en un log. */
    @Override
    public String toString() {
        return "Email[protegido]";
    }
}
