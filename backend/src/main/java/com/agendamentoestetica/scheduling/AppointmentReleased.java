package com.agendamentoestetica.scheduling;

import java.time.Instant;
import java.util.UUID;

/**
 * O atendimento não vai mais acontecer. É publicado dentro da transação da mudança: se quem escuta falhar, ela também
 * não é gravada.
 *
 * @param startsAt quando o atendimento começaria
 */
public record AppointmentReleased(
        UUID appointmentId, UUID unitId, UUID clientId, Instant startsAt, Cause cause) {

    public enum Cause {
        CLIENT_CANCELLED,
        ESTABLISHMENT_CANCELLED,
        NO_SHOW
    }
}
