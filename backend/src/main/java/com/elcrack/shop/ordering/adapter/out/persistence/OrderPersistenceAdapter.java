package com.elcrack.shop.ordering.adapter.out.persistence;

import com.elcrack.shop.catalog.adapter.out.persistence.ProductJpaEntity;
import com.elcrack.shop.identity.adapter.out.persistence.UserJpaEntity;
import com.elcrack.shop.ordering.application.port.out.OrderRepository;
import com.elcrack.shop.ordering.domain.Order;
import com.elcrack.shop.ordering.domain.OrderLine;
import com.elcrack.shop.shared.domain.Money;
import com.elcrack.shop.shared.domain.PageQuery;
import com.elcrack.shop.shared.domain.PageResult;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class OrderPersistenceAdapter implements OrderRepository {

    private final OrderJpaRepository jpa;
    private final EntityManager entityManager;
    private final JdbcClient jdbc;

    OrderPersistenceAdapter(OrderJpaRepository jpa, EntityManager entityManager, JdbcClient jdbc) {
        this.jpa = jpa;
        this.entityManager = entityManager;
        this.jdbc = jdbc;
    }

    @Override
    public void create(Order order) {
        OrderJpaEntity entity = new OrderJpaEntity(order.id());
        entity.user = entityManager.getReference(UserJpaEntity.class, order.userId());
        entity.idempotencyKey = order.idempotencyKey();
        entity.address = new AddressEmbeddable(order.address());
        entity.placedAt = order.createdAt();
        order.lines().forEach(line -> entity.items.add(new OrderItemJpaEntity(entity,
                entityManager.getReference(ProductJpaEntity.class, line.productId()),
                line.productName(), line.unitPrice().amount(), line.quantity())));
        jpa.saveAndFlush(entity);
    }

    @Override
    public Optional<Order> findByIdempotencyKey(UUID userId, UUID key) {
        // Sin este candado, un reintento veloz de la última unidad respondería "agotado" aunque el pedido exista.
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))").param(userId + ":" + key)
                .query((rs, row) -> true).single();
        return jpa.findByUserIdAndIdempotencyKey(userId, key).map(OrderPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<Order> findByIdAndUser(UUID orderId, UUID userId) {
        return jpa.findByIdAndUserId(orderId, userId).map(OrderPersistenceAdapter::toDomain);
    }

    @Override
    public PageResult<Order> findByUser(UUID userId, PageQuery query) {
        Page<OrderJpaEntity> page = jpa.findByUserId(userId, PageRequest.of(query.page(), query.size(),
                Sort.by("placedAt").descending().and(Sort.by("id"))));
        return new PageResult<>(page.map(OrderPersistenceAdapter::toDomain).getContent(),
                query.page(), query.size(), page.getTotalElements());
    }

    private static Order toDomain(OrderJpaEntity e) {
        return new Order(e.getId(), e.user.getId(), e.idempotencyKey,
                e.items.stream().map(i -> new OrderLine(i.product.getId(), i.productName,
                        new Money(i.unitPrice), i.quantity)).toList(),
                e.address.toDomain(), e.placedAt);
    }
}
