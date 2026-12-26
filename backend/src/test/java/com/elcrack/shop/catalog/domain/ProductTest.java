package com.elcrack.shop.catalog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.elcrack.shop.shared.domain.DomainException;
import com.elcrack.shop.shared.domain.Money;
import java.math.BigDecimal;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

class ProductTest {

    private static final Money PRICE = new Money(BigDecimal.TEN);

    @Test
    void physicalProductsRunOut() {
        PhysicalProduct product = physical("Lámpara", PRICE, 2, 100);
        product.reserve(2);
        assertThat(product.stock()).isZero();
        assertThatThrownBy(() -> product.reserve(1)).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.code()).isEqualTo("OUT_OF_STOCK"));
    }

    @Test
    void digitalProductsDoNotRunOut() {
        DigitalProduct product = digital(5);
        product.reserve(1_000);
        product.reserve(1_000);
        assertThat(product.downloadSizeMb()).isEqualTo(5);
    }

    @Test
    void rejectsInvalidState() {
        assertInvalid(() -> digital(5).reserve(0));
        assertInvalid(() -> digital(0));
        assertInvalid(() -> physical(" ", PRICE, 1, 1));
        assertInvalid(() -> physical(null, PRICE, 1, 1));
        assertInvalid(() -> physical("x", Money.ZERO, 1, 1));
        assertInvalid(() -> physical("x", PRICE, -1, 1));
        assertInvalid(() -> physical("x", PRICE, 1, 0));
    }

    private static void assertInvalid(ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class);
    }

    private static PhysicalProduct physical(String name, Money price, int stock, int weight) {
        return new PhysicalProduct(UUID.randomUUID(), name, null, Category.HOME, price, stock, weight, 0);
    }

    private static DigitalProduct digital(int size) {
        return new DigitalProduct(UUID.randomUUID(), "Licencia", "x", Category.SOFTWARE, PRICE, size, 0);
    }
}
