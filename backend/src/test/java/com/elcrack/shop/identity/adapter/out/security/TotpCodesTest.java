package com.elcrack.shop.identity.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.elcrack.shop.identity.domain.Email;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TotpCodesTest {

    /** "12345678901234567890" en Base32: la clave pública de ejemplo del RFC 6238. */
    private static final String RFC_SAMPLE = "GEZDGNBVGY3TQOJQ".repeat(2);

    private final TotpCodes codes = new TotpCodes();

    @ParameterizedTest
    @CsvSource({"59,287082", "1111111109,081804", "1111111111,050471", "1234567890,005924", "2000000000,279037",
        "20000000000,353130"})
    void matchesTheRfcVectors(long seconds, String expected) {
        assertThat(codes.matchingStep(RFC_SAMPLE, expected, Instant.ofEpochSecond(seconds))).hasValue(seconds / 30);
    }

    @Test
    void toleratesOneStepOfDriftAndNoMore() {
        String code = TotpCodes.codeAt(RFC_SAMPLE, 100);
        assertThat(codes.matchingStep(RFC_SAMPLE, code, Instant.ofEpochSecond(99 * 30))).hasValue(100);
        assertThat(codes.matchingStep(RFC_SAMPLE, code, Instant.ofEpochSecond(101 * 30))).hasValue(100);
        assertThat(codes.matchingStep(RFC_SAMPLE, code, Instant.ofEpochSecond(102 * 30))).isEmpty();
        assertThat(codes.matchingStep(RFC_SAMPLE, "", Instant.ofEpochSecond(100 * 30))).isEmpty();
    }

    @Test
    void generatesUnpredictableSecretsAndReadableRecoveryCodes() {
        assertThat(codes.newSecret()).matches("[A-Z2-7]{32}").isNotEqualTo(codes.newSecret());
        assertThat(codes.newRecoveryCode()).matches("([A-Z2-7]{4}-){3}[A-Z2-7]{4}");
        assertThat(codes.enrollmentUri("ABC", new Email("ana+1@example.com")))
                .startsWith("otpauth://totp/elcrack:ana%2B1%40example.com?secret=ABC&issuer=elcrack");
    }
}
