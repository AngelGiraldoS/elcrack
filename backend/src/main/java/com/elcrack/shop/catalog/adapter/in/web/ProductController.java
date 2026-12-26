package com.elcrack.shop.catalog.adapter.in.web;

import com.elcrack.shop.catalog.application.port.in.ProductCatalogUseCase;
import com.elcrack.shop.catalog.application.port.in.ProductCatalogUseCase.ProductData;
import com.elcrack.shop.catalog.application.port.in.ProductCatalogUseCase.Search;
import com.elcrack.shop.catalog.application.port.in.ProductCatalogUseCase.Sort;
import com.elcrack.shop.catalog.application.port.in.ProductCatalogUseCase.Type;
import com.elcrack.shop.catalog.domain.Category;
import com.elcrack.shop.catalog.domain.DigitalProduct;
import com.elcrack.shop.catalog.domain.PhysicalProduct;
import com.elcrack.shop.catalog.domain.Product;
import com.elcrack.shop.shared.adapter.web.PageResponse;
import com.elcrack.shop.shared.domain.PageQuery;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Productos")
@RestController
@RequestMapping("/api/v1/products")
class ProductController {

    record ProductRequest(@NotNull Type type, @NotBlank @Size(max = 120) String name,
                          @Size(max = 2000) String description, @NotNull Category category,
                          @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
                          @Min(0) @Max(1_000_000) Integer stock, @Min(1) @Max(1_000_000) Integer weightGrams,
                          @Min(1) @Max(1_000_000) Integer downloadSizeMb, Long version) {
        ProductData toData() {
            return new ProductData(type, name, description, category, price, stock, weightGrams, downloadSizeMb);
        }
    }

    record ProductResponse(UUID id, Type type, String name, String description, Category category,
                           BigDecimal price, Integer stock, Integer weightGrams, Integer downloadSizeMb,
                           long version) {
        static ProductResponse from(Product product) {
            return switch (product) {
                case PhysicalProduct p -> new ProductResponse(p.id(), Type.PHYSICAL, p.name(), p.description(),
                        p.category(), p.price().amount(), p.stock(), p.weightGrams(), null, p.version());
                case DigitalProduct d -> new ProductResponse(d.id(), Type.DIGITAL, d.name(), d.description(),
                        d.category(), d.price().amount(), null, null, d.downloadSizeMb(), d.version());
            };
        }
    }

    private final ProductCatalogUseCase catalog;

    ProductController(ProductCatalogUseCase catalog) {
        this.catalog = catalog;
    }

    @Operation(summary = "Busca productos por nombre, categoría y rango de precio")
    @GetMapping
    PageResponse<ProductResponse> search(@RequestParam(required = false) @Size(max = 120) String name,
                                         @RequestParam(required = false) Category category,
                                         @RequestParam(required = false) @DecimalMin("0") @Digits(integer = 10, fraction = 2)
                                         BigDecimal minPrice,
                                         @RequestParam(required = false) @DecimalMin("0") @Digits(integer = 10, fraction = 2)
                                         BigDecimal maxPrice,
                                         @RequestParam(defaultValue = "NEWEST") Sort sort,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "12") int size) {
        return PageResponse.from(catalog.search(
                new Search(name, category, minPrice, maxPrice, sort, new PageQuery(page, size)))
                .map(ProductResponse::from));
    }

    @Operation(summary = "Detalle de un producto")
    @GetMapping("/{id}")
    ProductResponse get(@PathVariable UUID id) {
        return ProductResponse.from(catalog.get(id));
    }

    @Operation(summary = "Crea un producto (ADMIN)")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        Product product = catalog.create(request.toData());
        return ResponseEntity.created(URI.create("/api/v1/products/" + product.id()))
                .body(ProductResponse.from(product));
    }

    @Operation(summary = "Actualiza un producto (ADMIN)",
            description = "Con `version`, responde 409 si el producto cambió desde que se leyó")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    ProductResponse update(@PathVariable UUID id, @Valid @RequestBody ProductRequest request) {
        return ProductResponse.from(catalog.update(id, request.toData(), request.version()));
    }

    @Operation(summary = "Retira un producto del catálogo (ADMIN)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        catalog.delete(id);
    }
}
