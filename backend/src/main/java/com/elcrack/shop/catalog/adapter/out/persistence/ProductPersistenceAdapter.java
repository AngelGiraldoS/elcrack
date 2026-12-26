package com.elcrack.shop.catalog.adapter.out.persistence;

import com.elcrack.shop.catalog.application.port.in.ProductCatalogUseCase.Search;
import com.elcrack.shop.catalog.application.port.out.ProductRepository;
import com.elcrack.shop.catalog.domain.DigitalProduct;
import com.elcrack.shop.catalog.domain.PhysicalProduct;
import com.elcrack.shop.catalog.domain.Product;
import com.elcrack.shop.shared.domain.Money;
import com.elcrack.shop.shared.domain.PageResult;
import jakarta.persistence.criteria.Predicate;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
class ProductPersistenceAdapter implements ProductRepository {

    private final ProductJpaRepository jpa;

    ProductPersistenceAdapter(ProductJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public PageResult<Product> search(Search search) {
        Page<ProductJpaEntity> page = jpa.findAll(matching(search),
                PageRequest.of(search.page().page(), search.page().size(), order(search)));
        return new PageResult<>(page.map(ProductPersistenceAdapter::toDomain).getContent(),
                search.page().page(), search.page().size(), page.getTotalElements());
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return jpa.findByIdAndActiveTrue(id).map(ProductPersistenceAdapter::toDomain);
    }

    @Override
    public List<Product> findAllForUpdate(Collection<UUID> ids) {
        return jpa.findAllById(jpa.lockActive(ids)).stream().map(ProductPersistenceAdapter::toDomain).toList();
    }

    @Override
    public Product create(Product product) {
        ProductJpaEntity entity = switch (product) {
            case PhysicalProduct p -> new PhysicalProductJpaEntity(p.id());
            case DigitalProduct d -> new DigitalProductJpaEntity(d.id());
        };
        copy(product, entity);
        return toDomain(jpa.saveAndFlush(entity));
    }

    @Override
    public Product update(Product product) {
        ProductJpaEntity entity = jpa.findById(product.id()).orElseThrow();
        copy(product, entity);
        return toDomain(jpa.saveAndFlush(entity));
    }

    @Override
    public boolean deactivate(UUID id) {
        List<UUID> locked = jpa.lockActive(List.of(id));
        jpa.findAllById(locked).forEach(entity -> entity.active = false);
        return !locked.isEmpty();
    }

    private static Specification<ProductJpaEntity> matching(Search search) {
        return (root, query, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            filters.add(cb.isTrue(root.get("active")));
            if (search.name() != null && !search.name().isBlank()) {
                filters.add(cb.like(cb.function("search_text", String.class, root.get("name")),
                        "%" + escapeLike(withoutAccents(search.name())) + "%", '\\'));
            }
            if (search.category() != null) {
                filters.add(cb.equal(root.get("category"), search.category()));
            }
            if (search.minPrice() != null) {
                filters.add(cb.ge(root.get("price"), search.minPrice()));
            }
            if (search.maxPrice() != null) {
                filters.add(cb.le(root.get("price"), search.maxPrice()));
            }
            return cb.and(filters.toArray(Predicate[]::new));
        };
    }

    /** Equivale a search_text() de la base, para comparar ambos lados igual. */
    private static String withoutAccents(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    private static String escapeLike(String text) {
        return text.strip().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /** El id como desempate mantiene estable la paginación. */
    private static Sort order(Search search) {
        Sort sort = switch (search.sort()) {
            case NEWEST -> Sort.by("createdAt").descending();
            case PRICE_ASC -> Sort.by("price");
            case PRICE_DESC -> Sort.by("price").descending();
            case NAME -> Sort.by("name");
        };
        return sort.and(Sort.by("id"));
    }

    private static void copy(Product product, ProductJpaEntity entity) {
        entity.name = product.name();
        entity.description = product.description();
        entity.category = product.category();
        entity.price = product.price().amount();
        switch (product) {
            case PhysicalProduct p -> {
                var physical = (PhysicalProductJpaEntity) entity;
                physical.stock = p.stock();
                physical.weightGrams = p.weightGrams();
            }
            case DigitalProduct d -> ((DigitalProductJpaEntity) entity).downloadSizeMb = d.downloadSizeMb();
        }
    }

    private static Product toDomain(ProductJpaEntity e) {
        Money price = new Money(e.price);
        return switch (e) {
            case PhysicalProductJpaEntity p -> new PhysicalProduct(p.getId(), p.name, p.description, p.category,
                    price, p.stock, p.weightGrams, p.version);
            case DigitalProductJpaEntity d -> new DigitalProduct(d.getId(), d.name, d.description, d.category,
                    price, d.downloadSizeMb, d.version);
            default -> throw new IllegalStateException("Tipo de producto sin mapeo: " + e.getClass());
        };
    }
}
