package com.elcrack.shop.identity.adapter.out.persistence;

import com.elcrack.shop.identity.domain.Role;
import com.elcrack.shop.shared.adapter.crypto.EncryptedStringConverter;
import com.elcrack.shop.shared.adapter.persistence.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "users")
public class UserJpaEntity extends AuditableEntity {

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "email_cipher", nullable = false)
    String email;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "email_index", nullable = false, length = 64)
    String emailIndex;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "full_name_cipher", nullable = false)
    String fullName;

    @Column(name = "password_hash", nullable = false)
    String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Role role;

    @Column(name = "failed_attempts", nullable = false)
    int failedAttempts;

    @Column(name = "locked_until")
    Instant lockedUntil;

    protected UserJpaEntity() {
    }

    UserJpaEntity(UUID id) {
        super(id);
    }
}
