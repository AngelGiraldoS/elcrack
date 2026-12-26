package com.elcrack.shop.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.elcrack.shop.shared.domain.DomainException;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class IdentityDomainTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final Email EMAIL = new Email("valentina@example.com");

    @Test
    void normalizesEmailAndHidesItFromLogs() {
        assertThat(new Email("  ANA@Example.COM ").value()).isEqualTo("ana@example.com");
        assertThat(EMAIL.toString()).doesNotContain("valentina");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ana", "ana@", "ana@localhost", "a b@example.com", "ana@example.com\nBcc: x@y.com"})
    void rejectsInvalidEmails(String value) {
        assertThatThrownBy(() -> new Email(value)).isInstanceOf(DomainException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"corta123", "aaaaaaaaaaaaaaaa", "xx-valentina-2026"})
    void rejectsWeakPasswords(String password) {
        assertThatThrownBy(() -> PasswordPolicy.validate(password, EMAIL)).isInstanceOf(DomainException.class);
    }

    @Test
    void rejectsPasswordAboveMaximum() {
        String tooLong = "abcdefg".repeat(20);
        assertThatThrownBy(() -> PasswordPolicy.validate(tooLong, EMAIL)).isInstanceOf(DomainException.class);
    }

    @Test
    void acceptsLongPassphrase() {
        assertThatCode(() -> PasswordPolicy.validate("caballo grapa bateria", EMAIL)).doesNotThrowAnyException();
        assertThatCode(() -> PasswordPolicy.validate("caballo grapa bo", new Email("bo@x.com")))
                .doesNotThrowAnyException();
    }

    @Test
    void locksOnFifthFailureAndUnlocksWithTime() {
        User user = User.create(EMAIL, " Ana ", "hash", Role.CUSTOMER);
        for (int i = 1; i < User.MAX_FAILED_ATTEMPTS; i++) {
            assertThat(user.registerFailedLogin(NOW)).isFalse();
        }
        assertThat(user.registerFailedLogin(NOW)).isTrue();
        assertThat(user.isLocked(NOW.plusSeconds(1))).isTrue();
        assertThat(user.isLocked(NOW.plus(User.LOCK_DURATION))).isFalse();

        user.registerSuccessfulLogin();
        assertThat(user.isLocked(NOW)).isFalse();
        assertThat(user.fullName()).isEqualTo("Ana");
    }
}
