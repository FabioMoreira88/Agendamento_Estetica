package com.agendamentoestetica.finance.internal;


import com.agendamentoestetica.organization.UnitFilters;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * @param status nulo para todas
 * @param from primeiro dia da previsão, e {@code to} o último
 */
record CardReceivableFilter(UUID unitId, CardReceivable.Status status, LocalDate from, LocalDate to) {

    Specification<CardReceivable> toSpecification(UnitScope scope) {
        return (receivable, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(UnitFilters.inScope(receivable.get("unitId"), scope, cb));
            if (unitId != null) {
                conditions.add(cb.equal(receivable.get("unitId"), unitId));
            }
            if (status != null) {
                Predicate settled = cb.isNotNull(receivable.get("settlementId"));
                Predicate cancelled = cb.equal(receivable.get("gross"), receivable.get("refunded"));
                conditions.add(
                        switch (status) {
                            case SETTLED -> settled;
                            case CANCELLED -> cb.and(cb.not(settled), cancelled);
                            case PENDING -> cb.and(cb.not(settled), cb.not(cancelled));
                        });
            }
            if (from != null) {
                conditions.add(cb.greaterThanOrEqualTo(receivable.get("dueOn"), from));
            }
            if (to != null) {
                conditions.add(cb.lessThanOrEqualTo(receivable.get("dueOn"), to));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
