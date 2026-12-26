package com.elcrack.shop.identity.application;

import com.elcrack.shop.identity.application.port.in.RecoverPasswordUseCase;
import com.elcrack.shop.identity.application.port.out.AccountNotifier;
import com.elcrack.shop.identity.application.port.out.AccountNotifier.Notice;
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
import com.elcrack.shop.identity.domain.User;
import com.elcrack.shop.shared.domain.DomainException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PasswordRecoveryService implements RecoverPasswordUseCase {

    /** Evita que un tercero llene de mensajes el correo de otra persona. */
    static final Duration MIN_INTERVAL = Duration.ofMinutes(1);

    private final UserRepository users;
    private final OneTimeTokenRepository oneTimeTokens;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordHasher hasher;
    private final NewPasswordCheck passwordCheck;
    private final TokenIssuer tokens;
    private final AccountNotifier notifier;
    private final SecurityAudit audit;
    private final Clock clock;

    public PasswordRecoveryService(UserRepository users, OneTimeTokenRepository oneTimeTokens,
                                   RefreshTokenRepository refreshTokens, PasswordHasher hasher,
                                   NewPasswordCheck passwordCheck, TokenIssuer tokens, AccountNotifier notifier,
                                   SecurityAudit audit, Clock clock) {
        this.users = users;
        this.oneTimeTokens = oneTimeTokens;
        this.refreshTokens = refreshTokens;
        this.hasher = hasher;
        this.passwordCheck = passwordCheck;
        this.tokens = tokens;
        this.notifier = notifier;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    public void requestReset(Email email) {
        Instant now = clock.instant();
        users.findByEmailForUpdate(email)
                .filter(user -> !oneTimeTokens.existsSince(user.id(), Purpose.PASSWORD_RESET, now.minus(MIN_INTERVAL)))
                .ifPresent(user -> {
                    String raw = tokens.newOpaqueToken();
                    oneTimeTokens.deleteAll(user.id(), Purpose.PASSWORD_RESET);
                    oneTimeTokens.save(
                            OneTimeToken.issue(user.id(), Purpose.PASSWORD_RESET, tokens.hashToken(raw), now));
                    notifier.sendPasswordReset(user, raw);
                    audit.record(Event.PASSWORD_RESET_REQUESTED, user.id());
                });
    }

    @Override
    public void resetPassword(String rawToken, String newPassword) {
        Instant now = clock.instant();
        OneTimeToken token = oneTimeTokens.find(tokens.hashToken(rawToken), Purpose.PASSWORD_RESET)
                .filter(found -> !found.isExpired(now))
                .orElseThrow(PasswordRecoveryService::invalidLink);
        User user = users.findByIdForUpdate(token.userId()).orElseThrow(PasswordRecoveryService::invalidLink);
        // Si la contraseña no sirve, el enlace sigue vigente para intentar con otra.
        passwordCheck.validate(newPassword, user.email());
        if (!oneTimeTokens.delete(token.id())) {
            throw invalidLink();
        }
        user.changePassword(hasher.hash(newPassword));
        users.update(user);
        refreshTokens.deleteByUser(user.id());
        oneTimeTokens.deleteAll(user.id(), Purpose.MFA_CHALLENGE);
        notifier.sendNotice(user, Notice.PASSWORD_CHANGED);
        audit.record(Event.PASSWORD_CHANGED, user.id());
    }

    private static DomainException invalidLink() {
        return DomainException.invalid("INVALID_RESET_LINK", "El enlace ya no sirve; pide uno nuevo");
    }
}
