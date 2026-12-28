package com.agendamentoestetica.finance.specification;

import com.agendamentoestetica.finance.entity.CashSession;
import com.agendamentoestetica.organization.UnitFilters;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * @param open nulo para todos
 * @param from primeiro dia de abertura, e {@code to} o último, no fuso de cada unidade
 */
public record CashSessionFilter(UUID unitId, Boolean open, LocalDate from, LocalDate to) {

    public Specification<CashSession> toSpecification(UnitScope scope, List<UnitSummary> units) {
        return (session, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(UnitFilters.inScope(session.get("unitId"), scope, cb));
            if (unitId != null) {
                conditions.add(cb.equal(session.get("unitId"), unitId));
            }
            if (open != null) {
                conditions.add(open ? cb.isNull(session.get("closedAt")) : cb.isNotNull(session.get("closedAt")));
            }
            if (from != null || to != null) {
                conditions.add(
                        UnitFilters.inDays(session.get("unitId"), session.get("openedAt"), from, to, units, cb));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
