package com.agendamentoestetica.audit.specification;

import com.agendamentoestetica.audit.entity.AuditLog;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public record AuditLogFilter(String entityType, UUID entityId, UUID actorId, UUID unitId, Instant from, Instant to) {

    public Specification<AuditLog> toSpecification(UnitScope scope) {
        return (log, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (!scope.everywhere()) {
                conditions.add(log.get("unitId").in(scope.unitIds()));
            }
            if (entityType != null) {
                conditions.add(cb.equal(log.get("entityType"), entityType));
            }
            if (entityId != null) {
                conditions.add(cb.equal(log.get("entityId"), entityId));
            }
            if (actorId != null) {
                conditions.add(cb.equal(log.get("actorId"), actorId));
            }
            if (unitId != null) {
                conditions.add(cb.equal(log.get("unitId"), unitId));
            }
            if (from != null) {
                conditions.add(cb.greaterThanOrEqualTo(log.<Instant>get("occurredAt"), from));
            }
            if (to != null) {
                conditions.add(cb.lessThan(log.<Instant>get("occurredAt"), to));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
