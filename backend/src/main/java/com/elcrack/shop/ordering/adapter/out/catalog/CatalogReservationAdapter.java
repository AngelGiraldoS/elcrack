package com.elcrack.shop.ordering.adapter.out.catalog;

import com.elcrack.shop.catalog.application.port.in.ReserveProductsUseCase;
import com.elcrack.shop.ordering.application.port.out.ProductReservation;
import com.elcrack.shop.ordering.domain.OrderLine;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Capa anticorrupción: pedidos no conoce el modelo de catálogo, solo este adaptador. */
@Component
class CatalogReservationAdapter implements ProductReservation {

    private final ReserveProductsUseCase catalog;

    CatalogReservationAdapter(ReserveProductsUseCase catalog) {
        this.catalog = catalog;
    }

    @Override
    public List<OrderLine> reserve(Map<UUID, Integer> quantities) {
        return catalog.reserve(quantities).stream()
                .map(p -> new OrderLine(p.id(), p.name(), p.price(), quantities.get(p.id())))
                .toList();
    }
}
