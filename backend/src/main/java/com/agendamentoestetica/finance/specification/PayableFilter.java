package com.agendamentoestetica.finance.specification;

import com.agendamentoestetica.finance.entity.Payable;
import com.agendamentoestetica.finance.enums.PayableStatus;
import com.agendamentoestetica.organization.UnitFilters;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** @param from primeiro dia de vencimento, e {@code to} o último */
public record PayableFilter(
        UUID unitId, PayableStatus status, UUID categoryId, UUID supplierId, LocalDate from, LocalDate to) {

    public Specification<Payable> toSpecification(UnitScope scope) {
        return (payable, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(UnitFilters.inScope(payable.get("unitId"), scope, cb));
            if (unitId != null) {
                conditions.add(cb.equal(payable.get("unitId"), unitId));
            }
            if (status != null) {
                conditions.add(cb.equal(payable.get("status"), status));
            }
            if (categoryId != null) {
                conditions.add(cb.equal(payable.get("categoryId"), categoryId));
            }
            if (supplierId != null) {
                conditions.add(cb.equal(payable.get("supplierId"), supplierId));
            }
            if (from != null) {
                conditions.add(cb.greaterThanOrEqualTo(payable.get("dueOn"), from));
            }
            if (to != null) {
                conditions.add(cb.lessThanOrEqualTo(payable.get("dueOn"), to));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
