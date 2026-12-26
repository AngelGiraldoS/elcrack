package com.elcrack.shop.identity.application.port.out;

import com.elcrack.shop.identity.domain.User;

/** Mensajes al correo de la cuenta. Un fallo de envío no interrumpe la operación. */
public interface AccountNotifier {

    enum Notice { PASSWORD_CHANGED, MFA_ENABLED, MFA_DISABLED }

    void sendPasswordReset(User user, String rawToken);

    void sendNotice(User user, Notice notice);
}
