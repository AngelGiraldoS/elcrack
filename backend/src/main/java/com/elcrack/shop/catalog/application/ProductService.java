package com.elcrack.shop.catalog.application;

import com.elcrack.shop.catalog.application.port.in.ProductCatalogUseCase;
import com.elcrack.shop.catalog.application.port.in.ReserveProductsUseCase;
import com.elcrack.shop.catalog.application.port.out.ProductRepository;
import com.elcrack.shop.catalog.domain.DigitalProduct;
import com.elcrack.shop.catalog.domain.PhysicalProduct;
import com.elcrack.shop.catalog.domain.Product;
import com.elcrack.shop.shared.domain.DomainException;
import com.elcrack.shop.shared.domain.Money;
import com.elcrack.shop.shared.domain.PageResult;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductService implements ProductCatalogUseCase, ReserveProductsUseCase {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Product> search(Search search) {
        if (search.minPrice() != null && search.maxPrice() != null
                && search.minPrice().compareTo(search.maxPrice()) > 0) {
            throw DomainException.invalid("INVALID_PRICE_RANGE", "El precio mínimo no puede superar al máximo");
        }
        return products.search(search);
    }

    @Override
    @Transactional(readOnly = true)
    public Product get(UUID id) {
        return products.findById(id).orElseThrow(ProductService::notFound);
    }

    @Override
    public Product create(ProductData data) {
        return products.create(build(UUID.randomUUID(), data));
    }

    @Override
    public Product update(UUID id, ProductData data, Long expectedVersion) {
        Product current = products.findAllForUpdate(List.of(id)).stream().findFirst()
                .orElseThrow(ProductService::notFound);
        // Una venta también cambia la versión: así, guardar un formulario abierto antes no repone lo ya vendido.
        if (expectedVersion != null && expectedVersion != current.version()) {
            throw DomainException.conflict("PRODUCT_CHANGED",
                    "El producto cambió mientras lo editabas; vuelve a abrirlo y revisa los datos");
        }
        Product updated = build(id, data);
        if (current.getClass() != updated.getClass()) {
            throw DomainException.invalid("TYPE_CHANGE", "No se puede cambiar el tipo de un producto existente");
        }
        return products.update(updated);
    }

    @Override
    public void delete(UUID id) {
        if (!products.deactivate(id)) {
            throw notFound();
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public List<Product> reserve(Map<UUID, Integer> quantities) {
        List<Product> found = products.findAllForUpdate(quantities.keySet());
        if (found.size() != quantities.size()) {
            throw DomainException.conflict("PRODUCT_UNAVAILABLE", "Uno de los productos ya no está disponible");
        }
        found.forEach(product -> {
            product.reserve(quantities.get(product.id()));
            products.update(product);
        });
        return found;
    }

    private static Product build(UUID id, ProductData data) {
        Money price = new Money(data.price());
        return switch (data.type()) {
            case PHYSICAL -> new PhysicalProduct(id, data.name(), data.description(), data.category(), price,
                    required(data.stock(), "stock"), required(data.weightGrams(), "weightGrams"), 0);
            case DIGITAL -> new DigitalProduct(id, data.name(), data.description(), data.category(), price,
                    required(data.downloadSizeMb(), "downloadSizeMb"), 0);
        };
    }

    private static int required(Integer value, String field) {
        if (value == null) {
            throw DomainException.invalid("INVALID_PRODUCT", "Falta " + field + " para este tipo de producto");
        }
        return value;
    }

    private static DomainException notFound() {
        return DomainException.notFound("PRODUCT_NOT_FOUND", "El producto no existe");
    }
}
