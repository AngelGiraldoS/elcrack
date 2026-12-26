package com.elcrack.shop.catalog.application.port.in;

import com.elcrack.shop.catalog.domain.Category;
import com.elcrack.shop.catalog.domain.Product;
import com.elcrack.shop.shared.domain.PageQuery;
import com.elcrack.shop.shared.domain.PageResult;
import java.math.BigDecimal;
import java.util.UUID;

public interface ProductCatalogUseCase {

    enum Type { PHYSICAL, DIGITAL }

    /** Lista cerrada de ordenamientos: el cliente nunca envía nombres de columnas. */
    enum Sort { NEWEST, PRICE_ASC, PRICE_DESC, NAME }

    /** Los atributos exclusivos de cada tipo llegan null cuando no aplican. */
    record ProductData(Type type, String name, String description, Category category, BigDecimal price,
                       Integer stock, Integer weightGrams, Integer downloadSizeMb) {
    }

    record Search(String name, Category category, BigDecimal minPrice, BigDecimal maxPrice, Sort sort,
                  PageQuery page) {
    }

    PageResult<Product> search(Search search);

    Product get(UUID id);

    Product create(ProductData data);

    /** @param expectedVersion versión que vio quien edita; null omite la comprobación */
    Product update(UUID id, ProductData data, Long expectedVersion);

    void delete(UUID id);
}
