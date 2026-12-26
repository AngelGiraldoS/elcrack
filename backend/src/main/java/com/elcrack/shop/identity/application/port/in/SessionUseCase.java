package com.elcrack.shop.identity.application.port.in;

import com.elcrack.shop.identity.domain.User;
import java.time.Duration;

public interface SessionUseCase {

    record Session(User user, String accessToken, Duration accessTokenTtl, String refreshToken,
                   Duration refreshTokenTtl) {
        @Override
        public String toString() {
            return "Session[protegida]";
        }
    }

    Session login(String email, String password);

    Session refresh(String refreshToken);

    void logout(String refreshToken);
}
