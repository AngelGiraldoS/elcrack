package com.elcrack.shop.catalog.application.port.in;

import com.elcrack.shop.catalog.domain.Product;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ReserveProductsUseCase {

    /** Reserva todo o nada, dentro de la transacción de quien llama. */
    List<Product> reserve(Map<UUID, Integer> quantitiesByProduct);
}
