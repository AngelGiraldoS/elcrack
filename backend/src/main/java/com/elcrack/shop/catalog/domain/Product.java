package com.elcrack.shop.catalog.domain;

import com.elcrack.shop.shared.domain.DomainException;
import com.elcrack.shop.shared.domain.Money;
import java.util.UUID;

/** Producto vendible. Cada subtipo decide qué significa reservar unidades (Template Method). */
public abstract sealed class Product permits PhysicalProduct, DigitalProduct {

    private final UUID id;
    private final String name;
    private final String description;
    private final Category category;
    private final Money price;
    private final long version;

    /** @param version cambia con cada modificación guardada, incluidas las ventas */
    protected Product(UUID id, String name, String description, Category category, Money price, long version) {
        if (name == null || name.isBlank()) {
            throw DomainException.invalid("INVALID_PRODUCT", "El nombre es obligatorio");
        }
        if (price.amount().signum() == 0) {
            throw DomainException.invalid("INVALID_PRODUCT", "El precio debe ser mayor que cero");
        }
        this.id = id;
        this.name = name.strip();
        this.description = description == null ? "" : description.strip();
        this.category = category;
        this.price = price;
        this.version = version;
    }

    public final void reserve(int quantity) {
        if (quantity < 1) {
            throw DomainException.invalid("INVALID_QUANTITY", "La cantidad debe ser al menos 1");
        }
        takeUnits(quantity);
    }

    protected abstract void takeUnits(int quantity);

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public Category category() {
        return category;
    }

    public Money price() {
        return price;
    }

    public long version() {
        return version;
    }
}
