package com.agendamentoestetica.scheduling;

import com.agendamentoestetica.scheduling.BookedAppointments.BookedAppointment;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Até quando o cliente muda um horário sozinho. Quem responde é o módulo que guarda o sinal, para que o aplicativo
 * nunca aceite um cancelamento que faria o cliente perdê-lo.
 */
public interface ChangeDeadlines {

    /** Antecedência, em horas, para mudar um horário marcado agora em cada unidade. */
    Map<UUID, Integer> findNoticeHours(Collection<UUID> unitIds);

    /** O último instante para mudar cada agendamento, pelo id. */
    Map<UUID, Instant> find(Collection<BookedAppointment> appointments);
}
