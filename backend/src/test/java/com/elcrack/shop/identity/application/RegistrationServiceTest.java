package com.elcrack.shop.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.elcrack.shop.identity.application.port.in.RegisterUserUseCase.Command;
import com.elcrack.shop.identity.application.port.out.BreachedPasswordChecker;
import com.elcrack.shop.identity.application.port.out.PasswordHasher;
import com.elcrack.shop.identity.application.port.out.SecurityAudit;
import com.elcrack.shop.identity.application.port.out.UserRepository;
import com.elcrack.shop.identity.domain.Role;
import com.elcrack.shop.identity.domain.User;
import com.elcrack.shop.shared.domain.DomainException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RegistrationServiceTest {

    private static final Command COMMAND = new Command("ana@example.com", "Ana", "caballo grapa bateria");

    private final UserRepository users = mock();
    private final PasswordHasher hasher = mock();
    private final BreachedPasswordChecker breached = mock();
    private final RegistrationService service =
            new RegistrationService(users, hasher, new NewPasswordCheck(breached), mock(SecurityAudit.class));

    @Test
    void registersCustomersWithHashedPassword() {
        given(hasher.hash(COMMAND.password())).willReturn("hashed");
        User user = service.register(COMMAND);
        assertThat(user.role()).isEqualTo(Role.CUSTOMER);
        assertThat(user.passwordHash()).isEqualTo("hashed");
        assertThat(COMMAND.toString()).doesNotContain("caballo", "ana");
    }

    @Test
    void rejectsBreachedPasswords() {
        given(breached.isBreached(COMMAND.password())).willReturn(true);
        assertThatThrownBy(() -> service.register(COMMAND)).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.code()).isEqualTo("BREACHED_PASSWORD"));
        verify(users, never()).create(any());
    }

    @Test
    void rejectsTakenEmail() {
        given(users.existsByEmail(any())).willReturn(true);
        assertThatThrownBy(() -> service.register(COMMAND)).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.code()).isEqualTo("EMAIL_TAKEN"));
    }

    @Test
    void createsTheAdminOnlyOnce() {
        given(hasher.hash(any())).willReturn("hashed");
        service.ensureAdmin(COMMAND);
        ArgumentCaptor<User> created = ArgumentCaptor.captor();
        verify(users).create(created.capture());
        assertThat(created.getValue().role()).isEqualTo(Role.ADMIN);

        given(users.existsByEmail(any())).willReturn(true);
        service.ensureAdmin(COMMAND);
        verify(users).create(any());
    }
}
