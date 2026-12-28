package com.agendamentoestetica.scheduling.internal;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Serviço com lugar na agenda.
 *
 * @param busyUntil fim para o profissional, com o intervalo
 * @param resources salas e equipamentos reservados, cada um com o fim da reserva
 */
record PlannedItem(
        RequestedService service,
        UUID professionalId,
        Instant startsAt,
        Instant endsAt,
        Instant busyUntil,
        Map<UUID, Instant> resources) {}
