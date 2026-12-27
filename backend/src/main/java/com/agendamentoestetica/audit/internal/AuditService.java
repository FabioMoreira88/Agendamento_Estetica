package com.agendamentoestetica.audit.internal;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.PageResponse;
import com.agendamentoestetica.shared.UnitScope;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class AuditService implements AuditTrail {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "occurredAt", "id");

    private final AuditLogRepository logs;

    AuditService(AuditLogRepository logs) {
        this.logs = logs;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditEntry entry) {
        recordAs(CurrentUser.id().orElse(null), entry);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordAs(UUID actorId, AuditEntry entry) {
        logs.save(new AuditLog(Instant.now().truncatedTo(ChronoUnit.MICROS), actorId, entry));
    }

    @Transactional(readOnly = true)
    PageResponse<AuditLogResponse> search(AuditLogFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope("audit:read");
        return PageResponse.of(
                logs.findAll(filter.toSpecification(scope), PageRequest.of(page, size, NEWEST_FIRST)),
                AuditLog::toResponse);
    }
}
