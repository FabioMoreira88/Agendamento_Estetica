package com.agendamentoestetica.mail.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** @param from endereço que aparece como remetente */
@ConfigurationProperties("app.mail")
public record MailSettings(String from) {}
