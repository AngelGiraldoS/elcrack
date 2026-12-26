package com.elcrack.shop.identity.adapter.out.persistence;

import com.elcrack.shop.identity.application.port.out.UserRepository;
import com.elcrack.shop.identity.domain.Email;
import com.elcrack.shop.identity.domain.User;
import com.elcrack.shop.shared.adapter.crypto.FieldCipher;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class UserPersistenceAdapter implements UserRepository {

    private final UserJpaRepository jpa;
    private final FieldCipher cipher;

    UserPersistenceAdapter(UserJpaRepository jpa, FieldCipher cipher) {
        this.jpa = jpa;
        this.cipher = cipher;
    }

    @Override
    public boolean existsByEmail(Email email) {
        return jpa.existsByEmailIndex(cipher.blindIndex(email.value()));
    }

    @Override
    public Optional<User> findByEmailForUpdate(Email email) {
        return jpa.findByEmailIndex(cipher.blindIndex(email.value())).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<User> findById(UUID id) {
        return jpa.findById(id).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<User> findByIdForUpdate(UUID id) {
        return jpa.findWithLockById(id).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public void create(User user) {
        UserJpaEntity entity = new UserJpaEntity(user.id());
        entity.email = user.email().value();
        entity.emailIndex = cipher.blindIndex(user.email().value());
        entity.fullName = user.fullName();
        entity.passwordHash = user.passwordHash();
        entity.role = user.role();
        jpa.saveAndFlush(entity);
    }

    @Override
    public void update(User user) {
        UserJpaEntity entity = jpa.findById(user.id()).orElseThrow();
        entity.passwordHash = user.passwordHash();
        entity.failedAttempts = user.failedAttempts();
        entity.lockedUntil = user.lockedUntil();
    }

    private static User toDomain(UserJpaEntity e) {
        return new User(e.getId(), new Email(e.email), e.fullName, e.passwordHash, e.role, e.failedAttempts,
                e.lockedUntil);
    }
}
