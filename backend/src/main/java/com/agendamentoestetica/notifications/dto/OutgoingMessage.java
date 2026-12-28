package com.agendamentoestetica.notifications.dto;

import com.agendamentoestetica.notifications.enums.NotificationText;
import com.agendamentoestetica.notifications.enums.NotificationType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * @param id o mesmo em todas as tentativas, para que quem recebe reconheça uma repetição
 * @param senderName a unidade que avisa
 * @param subjectId o agendamento, a conta, o pagamento, o sinal ou o pacote, conforme o tipo
 * @param validUntil depois deste momento o aviso não serve mais. Nulo quando serve sempre
 * @param text o texto usado, ou nulo nos avisos anteriores ao WhatsApp
 * @param values o que entra em cada lacuna do texto
 */
public record OutgoingMessage(
        UUID id,
        String senderName,
        String clientName,
        NotificationType type,
        UUID subjectId,
        Instant validUntil,
        String title,
        String body,
        NotificationText text,
        List<String> values) {}
