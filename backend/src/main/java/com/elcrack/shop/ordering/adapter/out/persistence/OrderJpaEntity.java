package com.elcrack.shop.ordering.adapter.out.persistence;

import com.elcrack.shop.identity.adapter.out.persistence.UserJpaEntity;
import com.elcrack.shop.shared.adapter.persistence.AuditableEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
class OrderJpaEntity extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    UserJpaEntity user;

    @Column(name = "idempotency_key", nullable = false, updatable = false)
    UUID idempotencyKey;

    @Embedded
    AddressEmbeddable address;

    @Column(name = "placed_at", nullable = false, updatable = false)
    Instant placedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("productName")
    List<OrderItemJpaEntity> items = new ArrayList<>();

    protected OrderJpaEntity() {
    }

    OrderJpaEntity(UUID id) {
        super(id);
    }
}
