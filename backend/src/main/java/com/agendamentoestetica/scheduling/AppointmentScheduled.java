package com.agendamentoestetica.scheduling;

import java.time.Instant;
import java.util.UUID;

/**
 * O atendimento foi pedido, marcado, confirmado ou mudou de horário. É publicado dentro da transação da mudança: se
 * quem escuta falhar, ela também não é gravada.
 *
 * @param startsAt quando o atendimento começa, já com a mudança
 * @param version muda a cada edição do agendamento, então distingue duas remarcações para o mesmo horário
 */
public record AppointmentScheduled(
        UUID appointmentId, UUID unitId, UUID clientId, Instant startsAt, long version, Change change) {

    public enum Change {
        /** O cliente pediu ou remarcou pelo aplicativo, e a recepção ainda vai confirmar. */
        REQUESTED,
        BOOKED,
        CONFIRMED,
        RESCHEDULED
    }
}
