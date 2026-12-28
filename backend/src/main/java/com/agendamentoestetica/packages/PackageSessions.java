package com.agendamentoestetica.packages;

import java.util.List;
import java.util.UUID;

/** Consulta das sessões usadas para os demais módulos. Não confere permissões. */
public interface PackageSessions {

    /** Impede que as contas dos pacotes mudem até o fim da transação atual. */
    List<ChargedSession> findByAppointmentForChange(UUID appointmentId);
}
