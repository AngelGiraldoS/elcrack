package com.elcrack.shop.identity.application;

import com.elcrack.shop.identity.application.port.out.MfaRepository;
import com.elcrack.shop.identity.application.port.out.OneTimeCodes;
import com.elcrack.shop.identity.application.port.out.TokenIssuer;
import com.elcrack.shop.identity.domain.MfaCredential;
import java.time.Instant;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Acepta un código de la aplicación o uno de respaldo, y lo gasta. */
@Component
public class SecondFactorCheck {

    private final MfaRepository mfa;
    private final OneTimeCodes codes;
    private final TokenIssuer tokens;

    public SecondFactorCheck(MfaRepository mfa, OneTimeCodes codes, TokenIssuer tokens) {
        this.mfa = mfa;
        this.codes = codes;
        this.tokens = tokens;
    }

    public boolean isEnabled(UUID userId) {
        return mfa.find(userId).filter(MfaCredential::confirmed).isPresent();
    }

    public boolean accept(UUID userId, String rawCode, Instant now) {
        MfaCredential credential = mfa.find(userId).filter(MfaCredential::confirmed).orElse(null);
        if (credential == null) {
            return false;
        }
        String code = normalize(rawCode);
        OptionalLong step = codes.matchingStep(credential.secret(), code, now);
        return step.isPresent() ? mfa.useStep(userId, step.getAsLong())
                : mfa.useRecoveryCode(userId, tokens.hashToken(code));
    }

    /** Las personas copian los códigos con espacios, guiones o minúsculas. */
    static String normalize(String code) {
        return code.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }
}
