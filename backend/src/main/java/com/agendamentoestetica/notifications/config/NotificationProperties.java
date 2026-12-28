package com.agendamentoestetica.notifications.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** @param emailFrom endereço que aparece como remetente */
@ConfigurationProperties("app.notifications")
public record NotificationProperties(String emailFrom) {}
