package com.agendamentoestetica.identity.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class AuthPropertiesTests {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "chave-curta"})
    void refusesAWeakSigningKey(String secret) {
        assertThatIllegalArgumentException().isThrownBy(() -> with(secret)).withMessageContaining("JWT_SECRET");
    }

    @Test
    void doesNotPrintTheSigningKey() {
        String secret = "0123456789abcdef0123456789abcdef";
        assertThat(with(secret).toString()).doesNotContain(secret);
    }

    private static AuthProperties with(String secret) {
        Duration any = Duration.ofMinutes(1);
        return new AuthProperties(secret, true, any, any, any, any, any, "Teste", 5, 50, any);
    }
}
