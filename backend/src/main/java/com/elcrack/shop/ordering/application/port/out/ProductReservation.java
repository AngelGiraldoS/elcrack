package com.elcrack.shop.ordering.application.port.out;

import com.elcrack.shop.ordering.domain.OrderLine;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Frontera con el catálogo: descuenta inventario y devuelve las líneas con precios del servidor. */
public interface ProductReservation {

    List<OrderLine> reserve(Map<UUID, Integer> quantities);
}
