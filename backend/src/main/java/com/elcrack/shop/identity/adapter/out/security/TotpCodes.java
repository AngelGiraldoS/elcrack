package com.elcrack.shop.identity.adapter.out.security;

import com.elcrack.shop.identity.application.port.out.OneTimeCodes;
import com.elcrack.shop.identity.domain.Email;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.OptionalLong;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * TOTP (RFC 6238) con HMAC-SHA1, seis dígitos y 30 segundos: lo único que admiten todas las aplicaciones.
 * Las colisiones de SHA-1 no afectan su uso dentro de HMAC.
 */
@Component
class TotpCodes implements OneTimeCodes {

    private static final String ISSUER = "elcrack";
    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int STEP_SECONDS = 30;
    private static final int SECRET_LENGTH = 32; // 160 bits
    private static final int RECOVERY_LENGTH = 16; // 80 bits

    private final SecureRandom random = new SecureRandom();

    @Override
    public String newSecret() {
        return randomBase32(SECRET_LENGTH);
    }

    @Override
    public String enrollmentUri(String secret, Email account) {
        return "otpauth://totp/%s:%s?secret=%s&issuer=%s&algorithm=SHA1&digits=6&period=%d".formatted(ISSUER,
                URLEncoder.encode(account.value(), StandardCharsets.UTF_8), secret, ISSUER, STEP_SECONDS);
    }

    /** Admite un intervalo antes y uno después, por relojes desajustados. */
    @Override
    public OptionalLong matchingStep(String secret, String code, Instant now) {
        long current = now.getEpochSecond() / STEP_SECONDS;
        for (long step = current - 1; step <= current + 1; step++) {
            if (MessageDigest.isEqual(codeAt(secret, step).getBytes(StandardCharsets.UTF_8),
                    code.getBytes(StandardCharsets.UTF_8))) {
                return OptionalLong.of(step);
            }
        }
        return OptionalLong.empty();
    }

    @Override
    public String newRecoveryCode() {
        return randomBase32(RECOVERY_LENGTH).replaceAll("(.{4})(?=.)", "$1-");
    }

    static String codeAt(String secret, long step) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(decode(secret), "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(step).array());
            int offset = hash[hash.length - 1] & 0xf;
            int number = ByteBuffer.wrap(hash, offset, Integer.BYTES).getInt() & 0x7fffffff;
            return "%06d".formatted(number % 1_000_000);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No fue posible calcular el código", e);
        }
    }

    private String randomBase32(int length) {
        return random.ints(length, 0, BASE32.length()).mapToObj(BASE32::charAt)
                .collect(StringBuilder::new, StringBuilder::append, StringBuilder::append).toString();
    }

    private static byte[] decode(String base32) {
        ByteBuffer bytes = ByteBuffer.allocate(base32.length() * 5 / 8);
        int buffer = 0;
        int bits = 0;
        for (char c : base32.toCharArray()) {
            buffer = (buffer << 5 | BASE32.indexOf(c)) & 0xfff;
            bits += 5;
            if (bits >= 8) {
                bits -= 8;
                bytes.put((byte) (buffer >> bits));
            }
        }
        return bytes.array();
    }
}
