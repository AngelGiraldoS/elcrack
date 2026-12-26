package com.elcrack.shop.identity.application;

import com.elcrack.shop.identity.application.port.in.ManageMfaUseCase;
import com.elcrack.shop.identity.application.port.out.AccountNotifier;
import com.elcrack.shop.identity.application.port.out.AccountNotifier.Notice;
import com.elcrack.shop.identity.application.port.out.MfaRepository;
import com.elcrack.shop.identity.application.port.out.OneTimeCodes;
import com.elcrack.shop.identity.application.port.out.PasswordHasher;
import com.elcrack.shop.identity.application.port.out.SecurityAudit;
import com.elcrack.shop.identity.application.port.out.SecurityAudit.Event;
import com.elcrack.shop.identity.application.port.out.TokenIssuer;
import com.elcrack.shop.identity.application.port.out.UserRepository;
import com.elcrack.shop.identity.domain.MfaCredential;
import com.elcrack.shop.identity.domain.User;
import com.elcrack.shop.shared.domain.DomainException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pide la contraseña aunque haya sesión: una sesión robada no basta para cambiar el segundo factor.
 * Los fallos cuentan para el bloqueo de la cuenta, por eso DomainException no revierte la transacción.
 */
@Service
@Transactional(noRollbackFor = DomainException.class)
public class MfaService implements ManageMfaUseCase {

    static final int RECOVERY_CODES = 10;

    private final UserRepository users;
    private final MfaRepository mfa;
    private final OneTimeCodes codes;
    private final SecondFactorCheck secondFactor;
    private final PasswordHasher hasher;
    private final TokenIssuer tokens;
    private final AccountNotifier notifier;
    private final SecurityAudit audit;
    private final Clock clock;

    public MfaService(UserRepository users, MfaRepository mfa, OneTimeCodes codes, SecondFactorCheck secondFactor,
                      PasswordHasher hasher, TokenIssuer tokens, AccountNotifier notifier, SecurityAudit audit,
                      Clock clock) {
        this.users = users;
        this.mfa = mfa;
        this.codes = codes;
        this.secondFactor = secondFactor;
        this.hasher = hasher;
        this.tokens = tokens;
        this.notifier = notifier;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Status status(UUID userId) {
        return new Status(secondFactor.isEnabled(userId), mfa.countRecoveryCodes(userId));
    }

    @Override
    public Enrollment startEnrollment(UUID userId, String password) {
        User user = lock(userId);
        requirePassword(user, password);
        requireDisabled(userId);
        String secret = codes.newSecret();
        mfa.savePending(userId, secret);
        return new Enrollment(secret, codes.enrollmentUri(secret, user.email()));
    }

    @Override
    public List<String> confirmEnrollment(UUID userId, String code) {
        User user = lock(userId);
        requireDisabled(userId);
        MfaCredential pending = mfa.find(userId).orElseThrow(
                () -> DomainException.conflict("MFA_NOT_STARTED", "Empieza de nuevo la activación"));
        OptionalLong step = codes.matchingStep(pending.secret(), SecondFactorCheck.normalize(code), clock.instant());
        if (step.isEmpty() || !mfa.useStep(userId, step.getAsLong())) {
            throw invalidCode();
        }
        List<String> recoveryCodes = Stream.generate(codes::newRecoveryCode).limit(RECOVERY_CODES).toList();
        mfa.activate(userId, recoveryCodes.stream().map(SecondFactorCheck::normalize).map(tokens::hashToken).toList());
        notifier.sendNotice(user, Notice.MFA_ENABLED);
        audit.record(Event.MFA_ENABLED, userId);
        return recoveryCodes;
    }

    @Override
    public void disable(UUID userId, String password, String code) {
        User user = lock(userId);
        requirePassword(user, password);
        if (!secondFactor.accept(userId, code, clock.instant())) {
            registerFailure(user, Event.MFA_FAILED);
            throw invalidCode();
        }
        mfa.delete(userId);
        notifier.sendNotice(user, Notice.MFA_DISABLED);
        audit.record(Event.MFA_DISABLED, userId);
    }

    private User lock(UUID userId) {
        return users.findByIdForUpdate(userId)
                .orElseThrow(() -> DomainException.notFound("USER_NOT_FOUND", "La cuenta no existe"));
    }

    private void requireDisabled(UUID userId) {
        if (secondFactor.isEnabled(userId)) {
            throw DomainException.conflict("MFA_ALREADY_ENABLED", "El segundo factor ya está activo");
        }
    }

    private void requirePassword(User user, String password) {
        if (user.isLocked(clock.instant())) {
            throw wrongPassword();
        }
        if (!hasher.matches(password, user.passwordHash())) {
            registerFailure(user, Event.LOGIN_FAILED);
            throw wrongPassword();
        }
    }

    private void registerFailure(User user, Event failure) {
        boolean locked = user.registerFailedLogin(clock.instant());
        users.update(user);
        audit.record(locked ? Event.ACCOUNT_LOCKED : failure, user.id());
    }

    // 422 y no 401: la sesión es válida y el navegador no debe intentar renovarla.
    private static DomainException wrongPassword() {
        return DomainException.invalid("WRONG_PASSWORD",
                "La contraseña no es correcta, o la cuenta está bloqueada temporalmente");
    }

    private static DomainException invalidCode() {
        return DomainException.invalid("INVALID_CODE", "El código no es válido o ya se usó");
    }
}
