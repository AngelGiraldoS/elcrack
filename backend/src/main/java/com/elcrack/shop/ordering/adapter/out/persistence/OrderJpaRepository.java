package com.elcrack.shop.ordering.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface OrderJpaRepository extends JpaRepository<OrderJpaEntity, UUID> {

    Optional<OrderJpaEntity> findByUserIdAndIdempotencyKey(UUID userId, UUID idempotencyKey);

    Optional<OrderJpaEntity> findByIdAndUserId(UUID id, UUID userId);

    Page<OrderJpaEntity> findByUserId(UUID userId, Pageable page);
}
