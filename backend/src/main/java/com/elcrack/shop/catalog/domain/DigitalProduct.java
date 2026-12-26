package com.elcrack.shop.catalog.domain;

import com.elcrack.shop.shared.domain.DomainException;
import com.elcrack.shop.shared.domain.Money;
import java.util.UUID;

public final class DigitalProduct extends Product {

    private final int downloadSizeMb;

    public DigitalProduct(UUID id, String name, String description, Category category, Money price,
                          int downloadSizeMb, long version) {
        super(id, name, description, category, price, version);
        if (downloadSizeMb < 1) {
            throw DomainException.invalid("INVALID_PRODUCT", "El tamaño de descarga debe ser positivo");
        }
        this.downloadSizeMb = downloadSizeMb;
    }

    @Override
    protected void takeUnits(int quantity) {
        // Las licencias digitales no se agotan.
    }

    public int downloadSizeMb() {
        return downloadSizeMb;
    }
}
