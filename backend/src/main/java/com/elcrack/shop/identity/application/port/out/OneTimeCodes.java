package com.elcrack.shop.identity.application.port.out;

import com.elcrack.shop.identity.domain.Email;
import java.time.Instant;
import java.util.OptionalLong;

/** Códigos temporales compatibles con las aplicaciones de autenticación. */
public interface OneTimeCodes {

    String newSecret();

    /** Dirección que la aplicación de autenticación lee desde el código QR. */
    String enrollmentUri(String secret, Email account);

    /** Intervalo de tiempo al que corresponde el código, o vacío si no es válido ahora. */
    OptionalLong matchingStep(String secret, String code, Instant now);

    String newRecoveryCode();
}
