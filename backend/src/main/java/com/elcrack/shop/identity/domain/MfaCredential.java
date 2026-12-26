package com.elcrack.shop.identity.domain;

import java.util.UUID;

/** Secreto TOTP de una cuenta. Hasta confirmarlo con un código no protege el ingreso. */
public record MfaCredential(UUID userId, String secret, boolean confirmed) {

    @Override
    public String toString() {
        return "MfaCredential[protegido]";
    }
}
