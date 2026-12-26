package com.elcrack.shop.identity.application.port.out;

import java.util.UUID;

/** Registro de eventos de seguridad. Nunca recibe correos, contraseñas ni tokens. */
public interface SecurityAudit {

    enum Event {
        USER_REGISTERED, LOGIN_SUCCEEDED, LOGIN_FAILED, ACCOUNT_LOCKED, REFRESH_REUSE_DETECTED, LOGGED_OUT
    }

    /** @param userId null cuando la cuenta no existe */
    void record(Event event, UUID userId);
}
