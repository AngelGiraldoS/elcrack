package com.elcrack.shop.shared.adapter.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class FieldCipherTest {

    private final FieldCipher cipher = cipher(1);

    @Test
    void sameValueProducesDifferentCiphertexts() {
        String first = cipher.encrypt("ana@example.com");
        assertThat(first).startsWith("v1:").doesNotContain("ana@").isNotEqualTo(cipher.encrypt("ana@example.com"));
        assertThat(cipher.decrypt(first)).isEqualTo("ana@example.com");
    }

    @Test
    void detectsTampering() {
        byte[] raw = Base64.getDecoder().decode(cipher.encrypt("secreto").substring(3));
        raw[raw.length - 1] ^= 1;
        String tampered = "v1:" + Base64.getEncoder().encodeToString(raw);
        assertThatThrownBy(() -> cipher.decrypt(tampered)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsOtherKeysVersionsAndSizes() {
        String value = cipher.encrypt("x");
        FieldCipher other = cipher(2);
        assertThatThrownBy(() -> other.decrypt(value)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> cipher.decrypt("v9:abc")).isInstanceOf(IllegalStateException.class);
        KeyProperties shortKey = new KeyProperties("YWJj", "YWJj", "x", "x");
        assertThatThrownBy(() -> new FieldCipher(shortKey)).isInstanceOf(IllegalStateException.class);
        assertThat(shortKey.toString()).doesNotContain("YWJj");
    }

    @Test
    void blindIndexIsStableButDependsOnTheKey() {
        assertThat(cipher.blindIndex("ana")).hasSize(64).isEqualTo(cipher.blindIndex("ana"))
                .isNotEqualTo(cipher(2).blindIndex("ana"));
    }

    @Test
    void converterKeepsNulls() {
        var converter = new EncryptedStringConverter(cipher);
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }

    private static FieldCipher cipher(int seed) {
        byte[] key = new byte[32];
        Arrays.fill(key, (byte) seed);
        String encoded = Base64.getEncoder().encodeToString(key);
        return new FieldCipher(new KeyProperties(encoded, encoded, "x", "x"));
    }
}
