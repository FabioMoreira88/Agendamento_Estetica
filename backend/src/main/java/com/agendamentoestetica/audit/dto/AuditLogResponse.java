package com.agendamentoestetica.audit.dto;

import com.agendamentoestetica.audit.AuditEntry;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditLogResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant occurredAt,
        @Schema(description = "Usuário que agiu; ausente em ações do sistema") UUID actorId,
        String actorName,
        UUID unitId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String action,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String entityType,
        UUID entityId,
        @Schema(description = "Nome atual do registro") String entityName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Map<String, AuditEntry.Change> changes) {}
