package com.agendamentoestetica.notifications.dto;

import com.agendamentoestetica.notifications.enums.NotificationText;
import com.agendamentoestetica.notifications.enums.NotificationType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * @param occurrence distingue dois acontecimentos do mesmo tipo sobre o mesmo assunto. Com ele repetido, o aviso não é
 *     criado de novo
 * @param values o que entra em cada lacuna do texto, na ordem
 * @param validUntil até quando faz sentido enviar, ou nulo
 */
public record NewNotification(
        UUID unitId,
        UUID clientId,
        NotificationType type,
        UUID subjectId,
        String occurrence,
        NotificationText text,
        List<String> values,
        Instant validUntil) {

    public String uniqueKey() {
        return type + ":" + subjectId + ":" + occurrence;
    }
}
