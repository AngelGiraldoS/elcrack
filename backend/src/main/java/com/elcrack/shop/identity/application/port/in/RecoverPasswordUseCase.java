package com.elcrack.shop.identity.application.port.in;

import com.elcrack.shop.identity.domain.Email;

public interface RecoverPasswordUseCase {

    /** No informa si la cuenta existe. */
    void requestReset(Email email);

    void resetPassword(String rawToken, String newPassword);
}
