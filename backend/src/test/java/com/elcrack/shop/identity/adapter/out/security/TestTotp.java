package com.elcrack.shop.identity.adapter.out.security;

import java.time.Instant;

/** Hace el papel de la aplicación de autenticación en las pruebas. */
public final class TestTotp {

    private TestTotp() {
    }

    public static String currentCode(String secret) {
        return TotpCodes.codeAt(secret, Instant.now().getEpochSecond() / 30);
    }
}
