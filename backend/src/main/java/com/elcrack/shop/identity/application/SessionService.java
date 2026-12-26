package com.elcrack.shop.identity.application;

import com.elcrack.shop.identity.application.port.in.GetProfileUseCase;
import com.elcrack.shop.identity.application.port.in.SessionUseCase;
import com.elcrack.shop.identity.application.port.out.PasswordHasher;
import com.elcrack.shop.identity.application.port.out.RefreshTokenRepository;
import com.elcrack.shop.identity.application.port.out.SecurityAudit;
import com.elcrack.shop.identity.application.port.out.SecurityAudit.Event;
import com.elcrack.shop.identity.application.port.out.TokenIssuer;
import com.elcrack.shop.identity.application.port.out.UserRepository;
import com.elcrack.shop.identity.domain.Email;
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
    private final PasswordHasher hasher;
    private final TokenIssuer tokens;
    private final SecurityAudit audit;
    private final Clock clock;

    public SessionService(UserRepository users, RefreshTokenRepository refreshTokens, PasswordHasher hasher,
                          TokenIssuer tokens, SecurityAudit audit, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.hasher = hasher;
        this.tokens = tokens;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    public Session login(String rawEmail, String password) {
        Instant now = clock.instant();
        User user = users.findByEmailForUpdate(new Email(rawEmail)).orElse(null);

        if (user == null || user.isLocked(now)) {
            hasher.simulateVerification(password);
            audit.record(Event.LOGIN_FAILED, user == null ? null : user.id());
            throw badCredentials();
        }
        if (!hasher.matches(password, user.passwordHash())) {
            boolean locked = user.registerFailedLogin(now);
            users.updateLoginState(user);
            audit.record(locked ? Event.ACCOUNT_LOCKED : Event.LOGIN_FAILED, user.id());
            throw badCredentials();
        }
        user.registerSuccessfulLogin();
        users.updateLoginState(user);
        audit.record(Event.LOGIN_SUCCEEDED, user.id());
        return openSession(user, UUID.randomUUID(), now);
    }

    @Override
    public Session refresh(String rawToken) {
        Instant now = clock.instant();
        RefreshToken current = refreshTokens.findByHash(tokens.hashRefreshToken(rawToken))
                .orElseThrow(SessionService::sessionExpired);

        if (current.isReplayed(now)) {
            refreshTokens.deleteFamily(current.familyId());
            audit.record(Event.REFRESH_REUSE_DETECTED, current.userId());
            throw sessionExpired();
        }
        // consume() falla si otra petición cerró la sesión después de leer el token.
        if (current.isExpired(now) || !refreshTokens.consume(current.id(), now)) {
            throw sessionExpired();
        }
        User user = users.findById(current.userId()).orElseThrow(SessionService::sessionExpired);
        return openSession(user, current.familyId(), now);
    }

    @Override
    public void logout(String rawToken) {
        refreshTokens.findByHash(tokens.hashRefreshToken(rawToken)).ifPresent(token -> {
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

    private Session openSession(User user, UUID familyId, Instant now) {
        String raw = tokens.generateRefreshToken();
        refreshTokens.save(RefreshToken.issue(user.id(), familyId, tokens.hashRefreshToken(raw),
                now.plus(tokens.refreshTokenTtl())));
        return new Session(user, tokens.issueAccessToken(user), tokens.accessTokenTtl(), raw,
                tokens.refreshTokenTtl());
    }

    private static DomainException badCredentials() {
        return DomainException.unauthenticated("BAD_CREDENTIALS",
                "Correo o contraseña incorrectos, o cuenta bloqueada temporalmente");
    }

    private static DomainException sessionExpired() {
        return DomainException.unauthenticated("SESSION_EXPIRED", "Tu sesión terminó; inicia sesión de nuevo");
    }
}
