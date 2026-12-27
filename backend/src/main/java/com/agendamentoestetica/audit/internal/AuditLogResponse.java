package com.agendamentoestetica.audit.internal;

import com.agendamentoestetica.audit.AuditEntry;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

record AuditLogResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant occurredAt,
        @Schema(description = "Usuário que agiu; ausente em ações do sistema") UUID actorId,
        UUID unitId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String action,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String entityType,
        UUID entityId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Map<String, AuditEntry.Change> changes) {}
