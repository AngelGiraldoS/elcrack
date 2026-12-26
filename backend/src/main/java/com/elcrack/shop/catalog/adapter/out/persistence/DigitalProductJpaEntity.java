package com.elcrack.shop.catalog.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "digital_products")
class DigitalProductJpaEntity extends ProductJpaEntity {

    @Column(name = "download_size_mb", nullable = false)
    int downloadSizeMb;

    protected DigitalProductJpaEntity() {
    }

    DigitalProductJpaEntity(UUID id) {
        super(id);
    }
}
