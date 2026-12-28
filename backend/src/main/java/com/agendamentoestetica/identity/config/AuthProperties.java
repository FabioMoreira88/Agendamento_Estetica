package com.agendamentoestetica.identity.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.Assert;

/**
 * @param jwtSecret chave que assina os tokens; trocar a chave invalida todos os tokens de acesso
 * @param secureCookies só desligue para desenvolver sem HTTPS
 * @param appName nome que assina os e-mails de acesso
 * @param refreshGrace por quanto tempo o refresh token anterior ainda vale, para abas que renovam ao mesmo tempo
 */
@ConfigurationProperties("app.auth")
public record AuthProperties(
        String jwtSecret,
        boolean secureCookies,
        Duration accessTokenTtl,
        Duration sessionTtl,
        Duration refreshGrace,
        Duration linkTtl,
        Duration codeTtl,
        String appName,
        int maxAttemptsPerAccount,
        int maxAttemptsPerAddress,
        Duration lockDuration) {

    public AuthProperties {
        Assert.isTrue(
                jwtSecret != null && jwtSecret.getBytes(StandardCharsets.UTF_8).length >= 32,
                "Defina JWT_SECRET com pelo menos 32 caracteres aleatórios");
    }

    @Override
    public String toString() {
        return "AuthProperties[jwtSecret=***]";
    }
}
