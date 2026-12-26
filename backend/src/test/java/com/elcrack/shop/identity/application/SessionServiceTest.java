package com.elcrack.shop.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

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
import com.elcrack.shop.identity.domain.Role;
import com.elcrack.shop.identity.domain.User;
import com.elcrack.shop.shared.domain.DomainException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SessionServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final UserRepository users = mock();
    private final RefreshTokenRepository refreshTokens = mock();
    private final OneTimeTokenRepository oneTimeTokens = mock();
    private final SecondFactorCheck secondFactor = mock();
    private final PasswordHasher hasher = mock();
    private final TokenIssuer tokens = mock();
    private final SecurityAudit audit = mock();
    private final SessionService service = new SessionService(users, refreshTokens, oneTimeTokens,
            secondFactor, hasher, tokens, audit,
            Clock.fixed(NOW, ZoneOffset.UTC));
    private final User user = User.create(new Email("ana@example.com"), "Ana", "stored", Role.CUSTOMER);

    @BeforeEach
    void setUp() {
        given(users.findByEmailForUpdate(user.email())).willReturn(Optional.of(user));
        given(users.findByIdForUpdate(user.id())).willReturn(Optional.of(user));
        given(tokens.refreshTokenTtl()).willReturn(Duration.ofDays(7));
        given(tokens.newOpaqueToken()).willReturn("new-raw");
        given(tokens.hashToken(any())).willAnswer(i -> "hash:" + i.getArgument(0));
    }

    @Test
    void storesOnlyTheHashOfTheRefreshToken() {
        given(hasher.matches("right", "stored")).willReturn(true);

        assertThat(service.login("ana@example.com", "right").session().refreshToken()).isEqualTo("new-raw");

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.captor();
        verify(refreshTokens).save(saved.capture());
        assertThat(saved.getValue().tokenHash()).isEqualTo("hash:new-raw");
    }

    @Test
    void unknownAccountCostsTheSameAsARealOne() {
        assertThatThrownBy(() -> service.login("nadie@example.com", "x")).isInstanceOf(DomainException.class);
        verify(hasher).simulateVerification("x");
        verify(audit).record(Event.LOGIN_FAILED, null);
    }

    @Test
    void lockedAccountRejectsEvenTheRightPassword() {
        given(hasher.matches("right", "stored")).willReturn(true);
        for (int i = 0; i < User.MAX_FAILED_ATTEMPTS; i++) {
            assertThatThrownBy(() -> service.login("ana@example.com", "wrong")).isInstanceOf(DomainException.class);
        }
        verify(audit).record(Event.ACCOUNT_LOCKED, user.id());
        assertThatThrownBy(() -> service.login("ana@example.com", "right")).isInstanceOf(DomainException.class);
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void rotationKeepsTheFamily() {
        RefreshToken current = stored(NOW.plusSeconds(60), null);
        given(refreshTokens.consume(current.id(), NOW)).willReturn(true);

        service.refresh("raw");

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.captor();
        verify(refreshTokens).save(saved.capture());
        assertThat(saved.getValue().familyId()).isEqualTo(current.familyId());
    }

    @Test
    void reuseRevokesTheWholeFamily() {
        RefreshToken current = stored(NOW.plusSeconds(60), NOW.minus(RefreshToken.RETRY_WINDOW).minusMillis(1));
        assertThatThrownBy(() -> service.refresh("raw")).isInstanceOf(DomainException.class);
        verify(refreshTokens).deleteFamily(current.familyId());
        verify(audit).record(Event.REFRESH_REUSE_DETECTED, user.id());
    }

    @Test
    void anImmediateRetryKeepsTheSession() {
        RefreshToken current = stored(NOW.plusSeconds(60), NOW.minus(RefreshToken.RETRY_WINDOW));
        given(refreshTokens.consume(current.id(), NOW)).willReturn(true);

        service.refresh("raw");

        verify(refreshTokens).save(any());
        verify(refreshTokens, never()).deleteFamily(any());
    }

    @Test
    void aSessionRevokedMeanwhileIsNotRevived() {
        RefreshToken current = stored(NOW.plusSeconds(60), null);
        given(refreshTokens.consume(current.id(), NOW)).willReturn(false);
        assertThatThrownBy(() -> service.refresh("raw")).isInstanceOf(DomainException.class);
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void expiredOrUnknownTokensAreRejected() {
        stored(NOW, null);
        assertThatThrownBy(() -> service.refresh("raw")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> service.refresh("other")).isInstanceOf(DomainException.class);
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void logoutRevokesTheFamilyAndIgnoresUnknownTokens() {
        RefreshToken current = stored(NOW.plusSeconds(60), null);
        service.logout("other");
        verify(refreshTokens, never()).deleteFamily(any());
        service.logout("raw");
        verify(refreshTokens).deleteFamily(current.familyId());
    }

    @Test
    void withSecondFactorThePasswordAloneOpensNoSession() {
        given(hasher.matches("right", "stored")).willReturn(true);
        given(secondFactor.isEnabled(user.id())).willReturn(true);

        var login = service.login("ana@example.com", "right");

        assertThat(login.session()).isNull();
        assertThat(login.mfaToken()).isEqualTo("new-raw");
        assertThat(login.toString()).doesNotContain("new-raw");
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void guessingCodesLocksTheAccountEvenIfThePasswordIsRepeated() {
        given(hasher.matches("right", "stored")).willReturn(true);
        given(secondFactor.isEnabled(user.id())).willReturn(true);
        challenge(NOW.plusSeconds(60));
        for (int i = 0; i < User.MAX_FAILED_ATTEMPTS; i++) {
            service.login("ana@example.com", "right");
            assertThatThrownBy(() -> service.completeLogin("mfa", "000000")).isInstanceOf(DomainException.class);
        }
        verify(audit).record(Event.ACCOUNT_LOCKED, user.id());

        given(secondFactor.accept(user.id(), "123456", NOW)).willReturn(true);
        assertThatThrownBy(() -> service.completeLogin("mfa", "123456")).isInstanceOf(DomainException.class);
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void theSecondStepExpiresAndWorksOnce() {
        given(secondFactor.accept(user.id(), "123456", NOW)).willReturn(true);
        challenge(NOW);
        assertThatThrownBy(() -> service.completeLogin("mfa", "123456")).isInstanceOf(DomainException.class);

        OneTimeToken current = challenge(NOW.plusSeconds(60));
        assertThatThrownBy(() -> service.completeLogin("mfa", "123456")).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.code()).isEqualTo("MFA_EXPIRED"));
        given(oneTimeTokens.delete(current.id())).willReturn(true);
        assertThat(service.completeLogin("mfa", "123456").refreshToken()).isEqualTo("new-raw");
    }

    private OneTimeToken challenge(Instant expiresAt) {
        var token = new OneTimeToken(UUID.randomUUID(), user.id(), Purpose.MFA_CHALLENGE, "hash:mfa", NOW, expiresAt);
        given(oneTimeTokens.find("hash:mfa", Purpose.MFA_CHALLENGE)).willReturn(Optional.of(token));
        return token;
    }

    private RefreshToken stored(Instant expiresAt, Instant consumedAt) {
        var token = new RefreshToken(UUID.randomUUID(), user.id(), UUID.randomUUID(), "hash:raw", expiresAt,
                consumedAt);
        given(refreshTokens.findByHash("hash:raw")).willReturn(Optional.of(token));
        return token;
    }
}
