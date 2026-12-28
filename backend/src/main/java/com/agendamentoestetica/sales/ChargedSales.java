package com.agendamentoestetica.sales;

import java.util.Optional;
import java.util.UUID;

/** Consulta de contas para os demais módulos. Não confere permissões. */
public interface ChargedSales {

    /** Impede que a conta mude até o fim da transação atual. */
    Optional<ChargedSale> findByAppointmentForChange(UUID appointmentId);
}
