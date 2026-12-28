package com.agendamentoestetica.commission.specification;

import com.agendamentoestetica.commission.entity.Commission;
import com.agendamentoestetica.commission.enums.CommissionStatus;
import com.agendamentoestetica.commission.service.CommissionAccess;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * @param status nulo para todas
 * @param from primeiro dia de atendimento, e {@code to} o último
 */
public record CommissionFilter(
        UUID unitId, UUID professionalId, CommissionStatus status, LocalDate from, LocalDate to) {

    public Specification<Commission> toSpecification(CommissionAccess.Reach reach) {
        return reach.<Commission>toSpecification().and((commission, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (unitId != null) {
                conditions.add(cb.equal(commission.get("unitId"), unitId));
            }
            if (professionalId != null) {
                conditions.add(cb.equal(commission.get("professionalId"), professionalId));
            }
            if (status != null) {
                Predicate ruled = cb.isNotNull(commission.get("source"));
                Predicate even = cb.equal(commission.get("due"), commission.get("paidOut"));
                Predicate complete = cb.equal(commission.get("due"), commission.get("amount"));
                conditions.add(
                        switch (status) {
                            case NO_RULE -> cb.not(ruled);
                            case PAYABLE -> cb.and(ruled, cb.not(even));
                            case WAITING_CLIENT -> cb.and(ruled, even, cb.not(complete));
                            case SETTLED -> cb.and(ruled, even, complete);
                        });
            }
            if (from != null) {
                conditions.add(cb.greaterThanOrEqualTo(commission.get("performedOn"), from));
            }
            if (to != null) {
                conditions.add(cb.lessThanOrEqualTo(commission.get("performedOn"), to));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        });
    }
}
