package com.elcrack.shop.ordering.application.port.in;

import com.elcrack.shop.ordering.domain.Order;
import com.elcrack.shop.ordering.domain.ShippingAddress;
import java.util.Map;
import java.util.UUID;

public interface PlaceOrderUseCase {

    record Command(UUID userId, UUID idempotencyKey, Map<UUID, Integer> quantities, ShippingAddress address) {
    }

    /** @param created false cuando es el reintento de un pedido ya existente */
    record Result(Order order, boolean created) {
    }

    Result place(Command command);
}
