package com.elcrack.shop.catalog.domain;

import com.elcrack.shop.shared.domain.DomainException;
import com.elcrack.shop.shared.domain.Money;
import java.util.UUID;

public final class PhysicalProduct extends Product {

    private int stock;
    private final int weightGrams;

    public PhysicalProduct(UUID id, String name, String description, Category category, Money price,
                           int stock, int weightGrams, long version) {
        super(id, name, description, category, price, version);
        if (stock < 0 || weightGrams < 1) {
            throw DomainException.invalid("INVALID_PRODUCT", "El stock no puede ser negativo y el peso debe ser positivo");
        }
        this.stock = stock;
        this.weightGrams = weightGrams;
    }

    @Override
    protected void takeUnits(int quantity) {
        if (quantity > stock) {
            throw DomainException.conflict("OUT_OF_STOCK",
                    "No hay unidades suficientes de «" + name() + "»; disponibles: " + stock);
        }
        stock -= quantity;
    }

    public int stock() {
        return stock;
    }

    public int weightGrams() {
        return weightGrams;
    }
}
