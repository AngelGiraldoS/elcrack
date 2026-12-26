package com.elcrack.shop.identity.application.port.in;

import com.elcrack.shop.identity.domain.User;
import java.util.UUID;

public interface GetProfileUseCase {

    User profile(UUID userId);
}
