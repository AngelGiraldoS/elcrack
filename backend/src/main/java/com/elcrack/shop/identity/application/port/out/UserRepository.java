package com.elcrack.shop.identity.application.port.out;

import com.elcrack.shop.identity.domain.Email;
import com.elcrack.shop.identity.domain.User;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    boolean existsByEmail(Email email);

    /** Bloquea la fila para que intentos paralelos no eludan el contador de fallos. */
    Optional<User> findByEmailForUpdate(Email email);

    Optional<User> findById(UUID id);

    Optional<User> findByIdForUpdate(UUID id);

    void create(User user);

    void update(User user);
}
