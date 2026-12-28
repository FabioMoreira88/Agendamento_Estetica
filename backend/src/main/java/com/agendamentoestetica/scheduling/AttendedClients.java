package com.agendamentoestetica.scheduling;

import com.agendamentoestetica.shared.UnitScope;
import java.util.UUID;

/** Diz aos demais módulos quem atende cada cliente. Não confere permissões. */
public interface AttendedClients {

    /** Se o profissional ligado ao usuário tem atendimento com o cliente, sem contar cancelamentos e faltas. */
    boolean isAttendedBy(UUID clientId, UUID userId, UnitScope units);
}
