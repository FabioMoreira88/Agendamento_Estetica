package com.agendamentoestetica.audit.controller;

import com.agendamentoestetica.audit.dto.AuditLogResponse;
import com.agendamentoestetica.audit.service.AuditService;
import com.agendamentoestetica.audit.specification.AuditLogFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-logs")
@Tag(name = "Auditoria")
public class AuditLogController {

    private final AuditService audit;

    public AuditLogController(AuditService audit) {
        this.audit = audit;
    }

    @GetMapping
    @Operation(
            operationId = "listAuditLogs",
            summary = "Consultar a auditoria, do mais recente ao mais antigo",
            description = "Quem tem a permissão só em algumas unidades vê apenas os registros delas")
    public PageResponse<AuditLogResponse> list(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(required = false) UUID actorId,
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return audit.search(new AuditLogFilter(entityType, entityId, actorId, unitId, from, to), page, size);
    }
}
