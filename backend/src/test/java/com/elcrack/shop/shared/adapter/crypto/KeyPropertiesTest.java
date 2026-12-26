package com.elcrack.shop.shared.adapter.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/** La aplicación prefiere no arrancar antes que hacerlo con una clave ausente o predecible. */
class KeyPropertiesTest {

    private static final String[] ALL =
            {"app.keys.encryption=a", "app.keys.blind-index=b", "app.keys.jwt-private=c", "app.keys.jwt-public=d"};

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Config.class).withPropertyValues(ALL);

    @Test
    void startsWithEveryKey() {
        runner.run(context -> assertThat(context).hasNotFailed());
    }

    @ParameterizedTest
    @ValueSource(strings = {"encryption", "blind-index", "jwt-private", "jwt-public"})
    void refusesToStartIfAnyKeyIsMissing(String key) {
        runner.withPropertyValues("app.keys." + key + "=").run(context -> assertThat(context).hasFailed());
    }

    @Configuration
    @EnableConfigurationProperties(KeyProperties.class)
    static class Config {
    }
}
