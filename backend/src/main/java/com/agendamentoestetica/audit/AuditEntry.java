package com.agendamentoestetica.audit;

import java.util.Map;
import java.util.UUID;

/**
 * O que registrar. Não inclua senhas, tokens nem dados de saúde em {@code changes}.
 *
 * @param unitId unidade afetada, ou nulo quando a ação vale para a empresa inteira
 * @param changes campos alterados, com o valor anterior e o novo
 */
public record AuditEntry(String action, String entityType, UUID entityId, UUID unitId, Map<String, Change> changes) {

    public record Change(Object before, Object after) {}
}
