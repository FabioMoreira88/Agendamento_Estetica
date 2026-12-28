package com.agendamentoestetica.notifications.dto;

import com.agendamentoestetica.notifications.enums.NotificationType;
import java.time.Instant;
import java.util.UUID;

/**
 * @param occurrence distingue dois acontecimentos do mesmo tipo sobre o mesmo assunto. Com ele repetido, o aviso não é
 *     criado de novo
 * @param validUntil até quando faz sentido enviar, ou nulo
 */
public record NewNotification(
        UUID unitId,
        UUID clientId,
        NotificationType type,
        UUID subjectId,
        String occurrence,
        String title,
        String body,
        Instant validUntil) {

    public String uniqueKey() {
        return type + ":" + subjectId + ":" + occurrence;
    }
}
