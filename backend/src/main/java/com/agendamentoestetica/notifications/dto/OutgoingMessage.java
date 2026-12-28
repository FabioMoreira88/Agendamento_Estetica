package com.agendamentoestetica.notifications.dto;

import com.agendamentoestetica.notifications.enums.NotificationText;
import java.util.List;
import java.util.UUID;

/**
 * @param id o mesmo em todas as tentativas, para que quem recebe reconheça uma repetição
 * @param senderName a unidade que avisa
 * @param text o texto usado, ou nulo nos avisos anteriores ao WhatsApp
 * @param values o que entra em cada lacuna do texto
 */
public record OutgoingMessage(
        UUID id,
        String senderName,
        String clientName,
        String title,
        String body,
        NotificationText text,
        List<String> values) {}
