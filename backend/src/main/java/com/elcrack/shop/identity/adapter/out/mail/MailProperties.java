package com.elcrack.shop.identity.adapter.out.mail;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** @param publicUrl dirección de la tienda para los enlaces; nunca se toma del encabezado Host */
@Validated
@ConfigurationProperties("app.mail")
record MailProperties(@NotBlank String from, @NotBlank String publicUrl) {
}
