package com.elcrack.shop.identity.adapter.in.bootstrap;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.bootstrap")
record BootstrapProperties(String adminEmail, String adminPassword) {

    @Override
    public String toString() {
        return "BootstrapProperties[protegido]";
    }
}
