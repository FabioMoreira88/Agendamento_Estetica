package com.agendamentoestetica.scheduling;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Consulta de agendamentos para os demais módulos. Não confere permissões. */
public interface BookedAppointments {

    Optional<BookedAppointment> find(UUID id);

    /** Impede que o agendamento mude de situação até o fim da transação atual. */
    Optional<BookedAppointment> findForChange(UUID id);

    /** Atendimentos que ainda vão acontecer, com início depois de um instante e até outro. */
    List<BookedAppointment> findUpcoming(UUID unitId, Instant after, Instant until);

    /**
     * @param serviceIds na ordem em que são feitos
     * @param open se o cliente ainda não chegou e o horário continua marcado
     * @param requested se o cliente pediu o horário e a recepção ainda não respondeu
     */
    record BookedAppointment(
            UUID id,
            UUID unitId,
            UUID clientId,
            Instant startsAt,
            BigDecimal totalPrice,
            List<UUID> serviceIds,
            boolean open,
            boolean requested) {}
}
