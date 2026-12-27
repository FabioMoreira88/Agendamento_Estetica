package com.agendamentoestetica.audit.internal;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.PageResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        logs.save(new AuditLog(now, CurrentUser.id().orElse(null), entry));
    }

    @Transactional(readOnly = true)
    PageResponse<AuditLogResponse> search(AuditLogFilter filter, int page, int size) {
        return PageResponse.of(
                logs.findAll(filter.toSpecification(), PageRequest.of(page, size, NEWEST_FIRST)),
                AuditLog::toResponse);
    }
}
