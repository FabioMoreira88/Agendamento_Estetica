package com.agendamentoestetica.push;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * @param id identifica o aviso em {@link PushFailed}
 * @param data o que o aplicativo recebe junto, sem mostrar
 * @param validUntil até quando vale a pena entregar a um celular que estava desligado, ou nulo
 */
public record PushMessage(
        UUID id, UUID userId, String title, String body, Map<String, String> data, Instant validUntil) {}
