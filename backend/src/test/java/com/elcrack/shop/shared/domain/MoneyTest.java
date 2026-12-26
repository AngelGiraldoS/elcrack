package com.elcrack.shop.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class MoneyTest {

    @Test
    void operatesWithExactCents() {
        Money price = new Money(new BigDecimal("0.10"));
        assertThat(price.times(3).plus(new Money(new BigDecimal("0.2"))).amount()).isEqualByComparingTo("0.50");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "1.001"})
    void rejectsNegativeOrFractionalCents(String value) {
        BigDecimal amount = new BigDecimal(value);
        assertThatThrownBy(() -> new Money(amount)).isInstanceOf(DomainException.class);
    }

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> new Money(null)).isInstanceOf(DomainException.class);
    }

    @ParameterizedTest
    @CsvSource({"-1,10", "0,0", "0,51"})
    void pagesAreBounded(int page, int size) {
        assertThatThrownBy(() -> new PageQuery(page, size)).isInstanceOf(DomainException.class);
    }

    @Test
    void roundsTotalPagesUp() {
        assertThat(new PageResult<>(List.of(1), 0, 10, 21).totalPages()).isEqualTo(3);
    }
}
