package com.agendamentoestetica.professional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Horários já marcados. A agenda implementa esta interface, porque ela depende deste módulo, e não o contrário. Serve
 * para avisar quando uma folga ou um novo horário de trabalho atinge atendimentos futuros.
 */
public interface BookedTimes {

    record BookedTime(UUID appointmentId, Instant startsAt, Instant endsAt) {}

    /**
     * Serviços ainda não iniciados que terminam depois de {@code from}.
     *
     * @param professionalId nulo para a unidade inteira
     */
    List<BookedTime> findUpcoming(UUID unitId, UUID professionalId, Instant from);
}
