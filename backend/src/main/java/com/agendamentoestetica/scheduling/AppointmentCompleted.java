package com.agendamentoestetica.scheduling;

import java.time.Instant;
import java.util.UUID;

/**
 * Os serviços do atendimento foram feitos. É publicado dentro da transação da mudança: se quem escuta falhar, ela
 * também não é gravada.
 *
 * @param startsAt quando o atendimento estava marcado
 */
public record AppointmentCompleted(UUID appointmentId, UUID unitId, Instant startsAt) {}
