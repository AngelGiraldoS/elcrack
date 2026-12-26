package com.elcrack.shop.ordering.domain;

import com.elcrack.shop.shared.domain.Money;
import java.util.UUID;

/** Conserva nombre y precio del momento de la compra; cambios posteriores del catálogo no la alteran. */
public record OrderLine(UUID productId, String productName, Money unitPrice, int quantity) {

    public Money subtotal() {
        return unitPrice.times(quantity);
    }
}
