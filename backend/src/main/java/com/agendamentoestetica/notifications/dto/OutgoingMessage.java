package com.agendamentoestetica.notifications.dto;

import java.util.UUID;

/**
 * @param id o mesmo em todas as tentativas, para que quem recebe reconheça uma repetição
 * @param senderName a unidade que avisa
 */
public record OutgoingMessage(UUID id, String senderName, String clientName, String title, String body) {}
