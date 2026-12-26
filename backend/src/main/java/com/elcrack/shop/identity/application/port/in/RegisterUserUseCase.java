package com.elcrack.shop.identity.application.port.in;

import com.elcrack.shop.identity.domain.User;

public interface RegisterUserUseCase {

    record Command(String email, String fullName, String password) {
        @Override
        public String toString() {
            return "RegisterUser[protegido]";
        }
    }

    User register(Command command);

    /** Crea el primer administrador si no existe. Solo lo invoca el arranque, nunca la API. */
    void ensureAdmin(Command command);
}
