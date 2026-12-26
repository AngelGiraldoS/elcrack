package com.elcrack.shop.identity.adapter.in.bootstrap;

import com.elcrack.shop.identity.application.port.in.RegisterUserUseCase;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@EnableConfigurationProperties(BootstrapProperties.class)
class AdminBootstrap implements ApplicationRunner {

    private final BootstrapProperties properties;
    private final RegisterUserUseCase registration;

    AdminBootstrap(BootstrapProperties properties, RegisterUserUseCase registration) {
        this.properties = properties;
        this.registration = registration;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (StringUtils.hasText(properties.adminEmail()) && StringUtils.hasText(properties.adminPassword())) {
            registration.ensureAdmin(new RegisterUserUseCase.Command(
                    properties.adminEmail(), "Administrador", properties.adminPassword().strip()));
        }
    }
}
