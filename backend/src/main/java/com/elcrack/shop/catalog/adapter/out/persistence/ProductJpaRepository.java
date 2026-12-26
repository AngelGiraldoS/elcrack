package com.elcrack.shop.catalog.adapter.out.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.query.Param;

interface ProductJpaRepository extends JpaRepository<ProductJpaEntity, UUID>,
        JpaSpecificationExecutor<ProductJpaEntity> {

    Optional<ProductJpaEntity> findByIdAndActiveTrue(UUID id);

    // SQL nativo: PostgreSQL no permite FOR UPDATE sobre los LEFT JOIN de la herencia JOINED.
    @NativeQuery("SELECT id FROM products WHERE id IN (:ids) AND active ORDER BY id FOR UPDATE")
    List<UUID> lockActive(@Param("ids") Collection<UUID> ids);
}
