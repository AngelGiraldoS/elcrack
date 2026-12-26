package com.elcrack.shop.shared.adapter.crypto;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * Cifrado autenticado AES-256-GCM. Formato: {@code v1:base64(nonce || ciphertext || tag)}.
 * El prefijo de versión permite introducir una clave nueva sin perder los datos anteriores.
 */
@Component
public class FieldCipher {

    private static final String VERSION = "v1:";
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec encryptionKey;
    private final SecretKeySpec indexKey;

    public FieldCipher(KeyProperties keys) {
        this.encryptionKey = key(keys.encryption(), "AES");
        this.indexKey = key(keys.blindIndex(), "HmacSHA256");
    }

    public String encrypt(String plain) {
        try {
            byte[] nonce = new byte[NONCE_BYTES];
            random.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(TAG_BITS, nonce));
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            var payload = new ByteArrayOutputStream();
            payload.writeBytes(nonce);
            payload.writeBytes(encrypted);
            return VERSION + Base64.getEncoder().encodeToString(payload.toByteArray());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No fue posible cifrar el campo", e);
        }
    }

    public String decrypt(String stored) {
        if (!stored.startsWith(VERSION)) {
            throw new IllegalStateException("Versión de cifrado desconocida");
        }
        try {
            byte[] payload = Base64.getDecoder().decode(stored.substring(VERSION.length()));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey, new GCMParameterSpec(TAG_BITS, payload, 0, NONCE_BYTES));
            return new String(cipher.doFinal(payload, NONCE_BYTES, payload.length - NONCE_BYTES),
                    StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("El campo cifrado está dañado o fue alterado", e);
        }
    }

    /** Índice ciego: permite buscar por igualdad sin revelar el valor a quien solo tenga la base. */
    public String blindIndex(String plain) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(indexKey);
            return HexFormat.of().formatHex(mac.doFinal(plain.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No fue posible calcular el índice", e);
        }
    }

    private static SecretKeySpec key(String base64, String algorithm) {
        byte[] bytes = Base64.getDecoder().decode(base64.strip());
        if (bytes.length != 32) {
            throw new IllegalStateException("La clave " + algorithm + " debe tener 256 bits");
        }
        return new SecretKeySpec(bytes, algorithm);
    }
}
