package com.elcrack.shop.identity.application.port.out;

import com.elcrack.shop.identity.domain.MfaCredential;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MfaRepository {

    Optional<MfaCredential> find(UUID userId);

    /** Guarda un secreto sin confirmar y reemplaza el que estuviera pendiente. */
    void savePending(UUID userId, String secret);

    /** Registra el intervalo del código. Devuelve false si ese código, o uno posterior, ya se usó. */
    boolean useStep(UUID userId, long step);

    void activate(UUID userId, List<String> recoveryCodeHashes);

    /** Gasta un código de respaldo. Devuelve false si no existe o ya se usó. */
    boolean useRecoveryCode(UUID userId, String codeHash);

    int countRecoveryCodes(UUID userId);

    void delete(UUID userId);
}
