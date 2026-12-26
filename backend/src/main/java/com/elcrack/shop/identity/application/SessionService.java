package com.elcrack.shop.identity.application;

import com.elcrack.shop.identity.application.port.in.GetProfileUseCase;
import com.elcrack.shop.identity.application.port.in.SessionUseCase;
import com.elcrack.shop.identity.application.port.out.OneTimeTokenRepository;
import com.elcrack.shop.identity.application.port.out.PasswordHasher;
import com.elcrack.shop.identity.application.port.out.RefreshTokenRepository;
import com.elcrack.shop.identity.application.port.out.SecurityAudit;
import com.elcrack.shop.identity.application.port.out.SecurityAudit.Event;
import com.elcrack.shop.identity.application.port.out.TokenIssuer;
import com.elcrack.shop.identity.application.port.out.UserRepository;
import com.elcrack.shop.identity.domain.Email;
import com.elcrack.shop.identity.domain.OneTimeToken;
import com.elcrack.shop.identity.domain.OneTimeToken.Purpose;
import com.elcrack.shop.identity.domain.RefreshToken;
import com.elcrack.shop.identity.domain.User;
import com.elcrack.shop.shared.domain.DomainException;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Los fallos de autenticación modifican estado (contador, bloqueo, revocación de familia),
 * por eso DomainException no revierte la transacción en esta clase.
 */
@Service
@Transactional(noRollbackFor = DomainException.class)
public class SessionService implements SessionUseCase, GetProfileUseCase {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final OneTimeTokenRepository oneTimeTokens;
    private final SecondFactorCheck secondFactor;
    private final PasswordHasher hasher;
    private final TokenIssuer tokens;
    private final SecurityAudit audit;
    private final Clock clock;

    public SessionService(UserRepository users, RefreshTokenRepository refreshTokens,
                          OneTimeTokenRepository oneTimeTokens, SecondFactorCheck secondFactor,
                          PasswordHasher hasher, TokenIssuer tokens, SecurityAudit audit, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.oneTimeTokens = oneTimeTokens;
        this.secondFactor = secondFactor;
        this.hasher = hasher;
        this.tokens = tokens;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    public Login login(String rawEmail, String password) {
        Instant now = clock.instant();
        User user = users.findByEmailForUpdate(new Email(rawEmail)).orElse(null);

        if (user == null || user.isLocked(now)) {
            hasher.simulateVerification(password);
            audit.record(Event.LOGIN_FAILED, user == null ? null : user.id());
            throw badCredentials();
        }
        if (!hasher.matches(password, user.passwordHash())) {
            registerFailure(user, Event.LOGIN_FAILED, now);
            throw badCredentials();
        }
        if (secondFactor.isEnabled(user.id())) {
            // El contador de fallos no se reinicia aquí: permitiría probar códigos sin límite.
            String raw = tokens.newOpaqueToken();
            oneTimeTokens.save(OneTimeToken.issue(user.id(), Purpose.MFA_CHALLENGE, tokens.hashToken(raw), now));
            return new Login(null, raw);
        }
        return new Login(startSession(user, now), null);
    }

    @Override
    public Session completeLogin(String mfaToken, String code) {
        Instant now = clock.instant();
        OneTimeToken challenge = oneTimeTokens.find(tokens.hashToken(mfaToken), Purpose.MFA_CHALLENGE)
                .filter(found -> !found.isExpired(now))
                .orElseThrow(SessionService::challengeExpired);
        User user = users.findByIdForUpdate(challenge.userId()).orElseThrow(SessionService::challengeExpired);
        if (user.isLocked(now)) {
            audit.record(Event.MFA_FAILED, user.id());
            throw invalidCode();
        }
        if (!secondFactor.accept(user.id(), code, now)) {
            registerFailure(user, Event.MFA_FAILED, now);
            throw invalidCode();
        }
        // Falla si otra petición ya completó este ingreso o si la contraseña cambió entretanto.
        if (!oneTimeTokens.delete(challenge.id())) {
            throw challengeExpired();
        }
        return startSession(user, now);
    }

    @Override
    public Session refresh(String rawToken) {
        Instant now = clock.instant();
        RefreshToken current = refreshTokens.findByHash(tokens.hashToken(rawToken))
                .orElseThrow(SessionService::sessionExpired);

        if (current.isReplayed(now)) {
            refreshTokens.deleteFamily(current.familyId());
            audit.record(Event.REFRESH_REUSE_DETECTED, current.userId());
            throw sessionExpired();
        }
        // Este bloqueo ordena la renovación con un cambio de contraseña simultáneo, que cierra las sesiones.
        User user = users.findByIdForUpdate(current.userId()).orElseThrow(SessionService::sessionExpired);
        // consume() falla si otra petición cerró la sesión después de leer el token.
        if (current.isExpired(now) || !refreshTokens.consume(current.id(), now)) {
            throw sessionExpired();
        }
        return openSession(user, current.familyId(), now);
    }

    @Override
    public void logout(String rawToken) {
        refreshTokens.findByHash(tokens.hashToken(rawToken)).ifPresent(token -> {
            refreshTokens.deleteFamily(token.familyId());
            audit.record(Event.LOGGED_OUT, token.userId());
        });
    }

    @Override
    @Transactional(readOnly = true)
    public User profile(UUID userId) {
        return users.findById(userId)
                .orElseThrow(() -> DomainException.notFound("USER_NOT_FOUND", "La cuenta no existe"));
    }

    private Session startSession(User user, Instant now) {
        user.registerSuccessfulLogin();
        users.update(user);
        audit.record(Event.LOGIN_SUCCEEDED, user.id());
        return openSession(user, UUID.randomUUID(), now);
    }

    private void registerFailure(User user, Event failure, Instant now) {
        boolean locked = user.registerFailedLogin(now);
        users.update(user);
        audit.record(locked ? Event.ACCOUNT_LOCKED : failure, user.id());
    }

    private Session openSession(User user, UUID familyId, Instant now) {
        String raw = tokens.newOpaqueToken();
        refreshTokens.save(RefreshToken.issue(user.id(), familyId, tokens.hashToken(raw),
                now.plus(tokens.refreshTokenTtl())));
        return new Session(user, tokens.issueAccessToken(user), tokens.accessTokenTtl(), raw,
                tokens.refreshTokenTtl());
    }

    private static DomainException badCredentials() {
        return DomainException.unauthenticated("BAD_CREDENTIALS",
                "Correo o contraseña incorrectos, o cuenta bloqueada temporalmente");
    }

    private static DomainException invalidCode() {
        return DomainException.unauthenticated("INVALID_CODE",
                "El código no es válido o ya se usó, o la cuenta está bloqueada temporalmente");
    }

    private static DomainException challengeExpired() {
        return DomainException.unauthenticated("MFA_EXPIRED", "Pasó demasiado tiempo; ingresa de nuevo");
    }

    private static DomainException sessionExpired() {
        return DomainException.unauthenticated("SESSION_EXPIRED", "Tu sesión terminó; inicia sesión de nuevo");
    }
}
