package com.elcrack.shop.ordering.application.port.in;

import com.elcrack.shop.ordering.domain.Order;
import com.elcrack.shop.shared.domain.PageQuery;
import com.elcrack.shop.shared.domain.PageResult;
import java.util.UUID;

public interface OrderHistoryUseCase {

    PageResult<Order> history(UUID userId, PageQuery page);

    Order get(UUID userId, UUID orderId);
}
