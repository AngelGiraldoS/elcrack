package com.elcrack.shop.identity.application;

import com.elcrack.shop.identity.application.port.in.RegisterUserUseCase;
import com.elcrack.shop.identity.application.port.out.BreachedPasswordChecker;
import com.elcrack.shop.identity.application.port.out.PasswordHasher;
import com.elcrack.shop.identity.application.port.out.SecurityAudit;
import com.elcrack.shop.identity.application.port.out.UserRepository;
import com.elcrack.shop.identity.domain.Email;
import com.elcrack.shop.identity.domain.PasswordPolicy;
import com.elcrack.shop.identity.domain.Role;
import com.elcrack.shop.identity.domain.User;
import com.elcrack.shop.shared.domain.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RegistrationService implements RegisterUserUseCase {

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final BreachedPasswordChecker breachedPasswords;
    private final SecurityAudit audit;

    public RegistrationService(UserRepository users, PasswordHasher hasher,
                               BreachedPasswordChecker breachedPasswords, SecurityAudit audit) {
        this.users = users;
        this.hasher = hasher;
        this.breachedPasswords = breachedPasswords;
        this.audit = audit;
    }

    @Override
    public User register(Command command) {
        Email email = new Email(command.email());
        PasswordPolicy.validate(command.password(), email);
        if (breachedPasswords.isBreached(command.password())) {
            throw DomainException.invalid("BREACHED_PASSWORD",
                    "Esta contraseña apareció en una filtración pública; elige otra");
        }
        if (users.existsByEmail(email)) {
            throw DomainException.conflict("EMAIL_TAKEN", "Ya existe una cuenta con ese correo");
        }
        return create(email, command, Role.CUSTOMER);
    }

    @Override
    public void ensureAdmin(Command command) {
        Email email = new Email(command.email());
        if (!users.existsByEmail(email)) {
            PasswordPolicy.validate(command.password(), email);
            create(email, command, Role.ADMIN);
        }
    }

    private User create(Email email, Command command, Role role) {
        User user = User.create(email, command.fullName(), hasher.hash(command.password()), role);
        users.create(user);
        audit.record(SecurityAudit.Event.USER_REGISTERED, user.id());
        return user;
    }
}
