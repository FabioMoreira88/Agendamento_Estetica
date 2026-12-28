package com.agendamentoestetica.scheduling;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Consulta de agendamentos para os demais módulos. Não confere permissões. */
public interface BookedAppointments {

    Optional<BookedAppointment> find(UUID id);

    /** Impede que o agendamento mude de situação até o fim da transação atual. */
    Optional<BookedAppointment> findForChange(UUID id);

    /** @param open se o cliente ainda não chegou e o horário continua marcado */
    record BookedAppointment(
            UUID id, UUID unitId, UUID clientId, Instant startsAt, BigDecimal totalPrice, boolean open) {}
}
