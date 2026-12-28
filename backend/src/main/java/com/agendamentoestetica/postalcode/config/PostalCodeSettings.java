package com.agendamentoestetica.postalcode.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** @param cacheTtl por quanto tempo um endereço encontrado é reaproveitado, sem perguntar de novo */
@ConfigurationProperties("app.postal-code")
public record PostalCodeSettings(String apiUrl, Duration cacheTtl) {}
