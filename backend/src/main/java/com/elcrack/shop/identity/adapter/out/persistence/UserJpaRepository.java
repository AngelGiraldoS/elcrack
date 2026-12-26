package com.elcrack.shop.identity.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface UserJpaRepository extends JpaRepository<UserJpaEntity, UUID> {

    boolean existsByEmailIndex(String emailIndex);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserJpaEntity> findByEmailIndex(String emailIndex);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserJpaEntity> findWithLockById(UUID id);
}
