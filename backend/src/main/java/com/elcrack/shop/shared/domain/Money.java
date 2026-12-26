package com.elcrack.shop.shared.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Importe no negativo con dos decimales exactos; rechaza redondeos silenciosos. */
public record Money(BigDecimal amount) {

    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money {
        if (amount == null || amount.signum() < 0) {
            throw DomainException.invalid("INVALID_AMOUNT", "El importe no puede ser negativo");
        }
        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw DomainException.invalid("INVALID_AMOUNT", "El importe admite máximo dos decimales");
        }
    }

    public Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    public Money times(int quantity) {
        return new Money(amount.multiply(BigDecimal.valueOf(quantity)));
    }
}
