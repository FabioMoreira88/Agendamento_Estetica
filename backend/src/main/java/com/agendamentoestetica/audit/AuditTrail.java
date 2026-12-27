package com.agendamentoestetica.audit;

/** Porta de entrada da auditoria para os demais módulos. */
public interface AuditTrail {

    /** Grava na transação em andamento: se a ação falhar, o registro também não é gravado. */
    void record(AuditEntry entry);
}
