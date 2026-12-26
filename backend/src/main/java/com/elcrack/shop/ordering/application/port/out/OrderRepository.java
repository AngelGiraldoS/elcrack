package com.elcrack.shop.ordering.application.port.out;

import com.elcrack.shop.ordering.domain.Order;
import com.elcrack.shop.shared.domain.PageQuery;
import com.elcrack.shop.shared.domain.PageResult;
import java.util.Optional;
import java.util.UUID;

/** Toda lectura exige el dueño: así ningún caso de uso puede olvidar el filtro (IDOR). */
public interface OrderRepository {

    void create(Order order);

    /** Las peticiones simultáneas con la misma clave esperan a que termine la primera. */
    Optional<Order> findByIdempotencyKey(UUID userId, UUID key);

    Optional<Order> findByIdAndUser(UUID orderId, UUID userId);

    PageResult<Order> findByUser(UUID userId, PageQuery page);
}
