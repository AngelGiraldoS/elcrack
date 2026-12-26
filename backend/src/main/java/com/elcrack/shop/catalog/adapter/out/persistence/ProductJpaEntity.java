package com.elcrack.shop.catalog.adapter.out.persistence;

import com.elcrack.shop.catalog.domain.Category;
import com.elcrack.shop.shared.adapter.persistence.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "products")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class ProductJpaEntity extends AuditableEntity {

    @Column(nullable = false, length = 120)
    String name;

    @Column(nullable = false, length = 2000)
    String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Category category;

    @Column(nullable = false, precision = 12, scale = 2)
    BigDecimal price;

    @Column(nullable = false)
    boolean active = true;

    @Version
    @Column(nullable = false)
    long version;

    protected ProductJpaEntity() {
    }

    protected ProductJpaEntity(UUID id) {
        super(id);
    }
}
