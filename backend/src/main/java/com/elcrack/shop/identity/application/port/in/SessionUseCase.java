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

    /** Primer paso del ingreso: una sesión o, con segundo factor, el permiso para completarlo. */
    record Login(Session session, String mfaToken) {
        @Override
        public String toString() {
            return "Login[protegido]";
        }
    }

    Login login(String email, String password);

    Session completeLogin(String mfaToken, String code);

    Session refresh(String refreshToken);

    void logout(String refreshToken);
}
