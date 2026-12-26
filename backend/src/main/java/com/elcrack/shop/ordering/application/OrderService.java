package com.elcrack.shop.ordering.application;

import com.elcrack.shop.ordering.application.port.in.OrderHistoryUseCase;
import com.elcrack.shop.ordering.application.port.in.PlaceOrderUseCase;
import com.elcrack.shop.ordering.application.port.out.OrderRepository;
import com.elcrack.shop.ordering.application.port.out.ProductReservation;
import com.elcrack.shop.ordering.domain.Order;
import com.elcrack.shop.shared.domain.DomainException;
import com.elcrack.shop.shared.domain.PageQuery;
import com.elcrack.shop.shared.domain.PageResult;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderService implements PlaceOrderUseCase, OrderHistoryUseCase {

    private final OrderRepository orders;
    private final ProductReservation products;
    private final Clock clock;

    public OrderService(OrderRepository orders, ProductReservation products, Clock clock) {
        this.orders = orders;
        this.products = products;
        this.clock = clock;
    }

    @Override
    public Result place(Command command) {
        Optional<Order> previous = orders.findByIdempotencyKey(command.userId(), command.idempotencyKey());
        if (previous.isPresent()) {
            if (!previous.get().matches(command.quantities(), command.address())) {
                throw DomainException.conflict("IDEMPOTENCY_KEY_REUSED",
                        "La clave de idempotencia ya se usó con un pedido diferente");
            }
            return new Result(previous.get(), false);
        }
        // PostgreSQL guarda microsegundos; truncar mantiene iguales la respuesta inicial y el historial.
        Order order = new Order(UUID.randomUUID(), command.userId(), command.idempotencyKey(),
                products.reserve(command.quantities()), command.address(),
                clock.instant().truncatedTo(ChronoUnit.MICROS));
        orders.create(order);
        return new Result(order, true);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Order> history(UUID userId, PageQuery page) {
        return orders.findByUser(userId, page);
    }

    @Override
    @Transactional(readOnly = true)
    public Order get(UUID userId, UUID orderId) {
        return orders.findByIdAndUser(orderId, userId)
                .orElseThrow(() -> DomainException.notFound("ORDER_NOT_FOUND", "El pedido no existe"));
    }
}
