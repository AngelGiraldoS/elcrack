package com.elcrack.shop.identity.application.port.out;

public interface BreachedPasswordChecker {

    boolean isBreached(String rawPassword);
}
