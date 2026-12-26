package com.elcrack.shop.identity.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.password.CompromisedPasswordDecision;

class PwnedPasswordCheckerTest {

    @Test
    void onlyQueriesWhenEnabled() {
        assertThat(new PwnedPasswordChecker(true, p -> new CompromisedPasswordDecision(true)).isBreached("x")).isTrue();
        assertThat(new PwnedPasswordChecker(true, p -> new CompromisedPasswordDecision(false)).isBreached("x")).isFalse();
        assertThat(new PwnedPasswordChecker(false, p -> {
            throw new AssertionError("no debe consultar");
        }).isBreached("x")).isFalse();
    }
}
