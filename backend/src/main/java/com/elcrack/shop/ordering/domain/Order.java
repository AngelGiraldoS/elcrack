package com.elcrack.shop.ordering.domain;

import com.elcrack.shop.shared.domain.DomainException;
import com.elcrack.shop.shared.domain.Money;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public record Order(UUID id, UUID userId, UUID idempotencyKey, List<OrderLine> lines, ShippingAddress address,
                    Instant createdAt) {

    public Order {
        if (lines.isEmpty()) {
            throw DomainException.invalid("EMPTY_ORDER", "El pedido debe tener al menos un producto");
        }
        lines = List.copyOf(lines);
    }

    public Money total() {
        return lines.stream().map(OrderLine::subtotal).reduce(Money.ZERO, Money::plus);
    }

    /** Una clave repetida solo es un reintento legítimo si pide exactamente lo mismo. */
    public boolean matches(Map<UUID, Integer> quantities, ShippingAddress otherAddress) {
        return address.equals(otherAddress)
                && lines.stream().collect(Collectors.toMap(OrderLine::productId, OrderLine::quantity))
                        .equals(quantities);
    }
}
