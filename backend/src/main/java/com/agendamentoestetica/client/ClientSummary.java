package com.agendamentoestetica.client;

import java.util.UUID;

/**
 * @param phone telefone ou, na falta dele, o WhatsApp
 * @param preferences o que o cliente prefere no atendimento
 */
public record ClientSummary(
        UUID id, String name, String phone, String email, String preferences, String notes, boolean active) {}
