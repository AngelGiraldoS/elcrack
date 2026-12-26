package com.elcrack.shop.identity.application.port.in;

import java.util.List;
import java.util.UUID;

public interface ManageMfaUseCase {

    record Status(boolean enabled, int recoveryCodesLeft) {
    }

    record Enrollment(String secret, String uri) {
        @Override
        public String toString() {
            return "Enrollment[protegido]";
        }
    }

    Status status(UUID userId);

    Enrollment startEnrollment(UUID userId, String password);

    /** @return códigos de respaldo; es la única vez que se muestran */
    List<String> confirmEnrollment(UUID userId, String code);

    void disable(UUID userId, String password, String code);
}
