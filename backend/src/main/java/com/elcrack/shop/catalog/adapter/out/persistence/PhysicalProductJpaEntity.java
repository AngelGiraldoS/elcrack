package com.elcrack.shop.catalog.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "physical_products")
class PhysicalProductJpaEntity extends ProductJpaEntity {

    @Column(nullable = false)
    int stock;

    @Column(name = "weight_grams", nullable = false)
    int weightGrams;

    protected PhysicalProductJpaEntity() {
    }

    PhysicalProductJpaEntity(UUID id) {
        super(id);
    }
}
