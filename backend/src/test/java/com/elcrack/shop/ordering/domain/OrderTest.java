package com.elcrack.shop.ordering.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.elcrack.shop.shared.domain.DomainException;
import com.elcrack.shop.shared.domain.Money;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderTest {

    private static final ShippingAddress ADDRESS = new ShippingAddress("Ana", "Calle 1", "Bogotá", "110111", "CO");

    @Test
    void totalsLinesAndRecognizesRetries() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        Order order = order(List.of(line(a, "10.50", 2), line(b, "0.99", 1)));

        assertThat(order.total().amount()).isEqualByComparingTo("21.99");
        assertThat(order.matches(Map.of(a, 2, b, 1), ADDRESS)).isTrue();
        assertThat(order.matches(Map.of(a, 1, b, 1), ADDRESS)).isFalse();
        assertThat(order.matches(Map.of(a, 2, b, 1), new ShippingAddress("Luis", "x", "x", "x", "CO"))).isFalse();
        assertThat(ADDRESS.toString()).doesNotContain("Ana", "Calle");
    }

    @Test
    void rejectsEmptyOrders() {
        assertThatThrownBy(() -> order(List.of())).isInstanceOf(DomainException.class);
    }

    private static Order order(List<OrderLine> lines) {
        return new Order(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), lines, ADDRESS, Instant.EPOCH);
    }

    private static OrderLine line(UUID id, String price, int quantity) {
        return new OrderLine(id, "P", new Money(new BigDecimal(price)), quantity);
    }
}
