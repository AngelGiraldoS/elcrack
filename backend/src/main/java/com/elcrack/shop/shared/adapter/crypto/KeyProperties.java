package com.elcrack.shop.shared.adapter.crypto;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Material criptográfico. Se inyecta desde archivos; nunca tiene valores por defecto. */
@Validated
@ConfigurationProperties("app.keys")
public record KeyProperties(@NotBlank String encryption, @NotBlank String blindIndex,
                            @NotBlank String jwtPrivate, @NotBlank String jwtPublic) {

    @Override
    public String toString() {
        return "KeyProperties[protegido]";
    }
}
