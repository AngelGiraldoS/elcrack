package com.elcrack.shop.catalog.application.port.out;

import com.elcrack.shop.catalog.application.port.in.ProductCatalogUseCase.Search;
import com.elcrack.shop.catalog.domain.Product;
import com.elcrack.shop.shared.domain.PageResult;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Solo ve productos activos: un producto retirado no existe para el catálogo. */
public interface ProductRepository {

    PageResult<Product> search(Search search);

    Optional<Product> findById(UUID id);

    /** Bloquea las filas siempre en el mismo orden para evitar interbloqueos. */
    List<Product> findAllForUpdate(Collection<UUID> ids);

    /** Devuelve el producto con la versión guardada, igual que {@link #update}. */
    Product create(Product product);

    Product update(Product product);

    boolean deactivate(UUID id);
}
