package com.agendamentoestetica.client;

import java.util.UUID;

/**
 * @param phone telefone ou, na falta dele, o WhatsApp
 * @param noticesNumber número que recebe avisos pelo WhatsApp, com o código do país. Nulo quando o cliente não aceitou
 * @param preferences o que o cliente prefere no atendimento
 */
public record ClientSummary(
        UUID id,
        String name,
        String phone,
        String email,
        String noticesNumber,
        String preferences,
        String notes,
        boolean active) {}
