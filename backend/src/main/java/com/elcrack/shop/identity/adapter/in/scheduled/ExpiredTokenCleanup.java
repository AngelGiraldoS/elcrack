package com.elcrack.shop.identity.adapter.in.scheduled;

import com.elcrack.shop.identity.application.port.out.OneTimeTokenRepository;
import com.elcrack.shop.identity.application.port.out.RefreshTokenRepository;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class ExpiredTokenCleanup {

    private final RefreshTokenRepository tokens;
    private final OneTimeTokenRepository oneTimeTokens;
    private final Clock clock;

    ExpiredTokenCleanup(RefreshTokenRepository tokens, OneTimeTokenRepository oneTimeTokens, Clock clock) {
        this.tokens = tokens;
        this.oneTimeTokens = oneTimeTokens;
        this.clock = clock;
    }

    @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT1H")
    void purge() {
        tokens.deleteExpired(clock.instant());
        oneTimeTokens.deleteExpired(clock.instant());
    }
}
