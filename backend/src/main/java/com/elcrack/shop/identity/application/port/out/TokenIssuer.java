package com.elcrack.shop.identity.application.port.out;

import com.elcrack.shop.identity.domain.User;
import java.time.Duration;

public interface TokenIssuer {

    String issueAccessToken(User user);

    Duration accessTokenTtl();

    Duration refreshTokenTtl();

    String generateRefreshToken();

    String hashRefreshToken(String rawToken);
}
