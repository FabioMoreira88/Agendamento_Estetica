package com.agendamentoestetica.audit;

import java.util.UUID;

/** Porta de entrada da auditoria para os demais módulos. */
public interface AuditTrail {

    /** Grava na transação em andamento: se a ação falhar, o registro também não é gravado. */
    void record(AuditEntry entry);

    /** Para ações em que a pessoa ainda não está autenticada na chamada, como o próprio login. */
    void recordAs(UUID actorId, AuditEntry entry);
}
