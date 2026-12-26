package com.elcrack.shop.ordering.adapter.out.persistence;

import com.elcrack.shop.catalog.adapter.out.persistence.ProductJpaEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Entidad asociativa Pedido–Producto: la relación tiene atributos propios (cantidad y precio pagado). */
@Entity
@Table(name = "order_items")
class OrderItemJpaEntity {

    @Id
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    OrderJpaEntity order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    ProductJpaEntity product;

    @Column(name = "product_name", nullable = false, length = 120)
    String productName;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    BigDecimal unitPrice;

    @Column(nullable = false)
    int quantity;

    protected OrderItemJpaEntity() {
    }

    OrderItemJpaEntity(OrderJpaEntity order, ProductJpaEntity product, String productName, BigDecimal unitPrice,
                       int quantity) {
        this.id = UUID.randomUUID();
        this.order = order;
        this.product = product;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }
}
