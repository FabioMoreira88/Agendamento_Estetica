package com.agendamentoestetica.sales.specification;

import com.agendamentoestetica.organization.UnitFilters;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.entity.Sale;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * @param settled nulo para todas, verdadeiro para as quitadas e falso para as que têm valor a receber
 * @param from primeiro dia, e {@code to} o último, no fuso de cada unidade
 */
public record SaleFilter(
        UUID unitId, UUID clientId, UUID appointmentId, Boolean settled, LocalDate from, LocalDate to) {

    public Specification<Sale> toSpecification(UnitScope scope, List<UnitSummary> units) {
        return (sale, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(UnitFilters.inScope(sale.get("unitId"), scope, cb));
            if (unitId != null) {
                conditions.add(cb.equal(sale.get("unitId"), unitId));
            }
            if (clientId != null) {
                conditions.add(cb.equal(sale.get("clientId"), clientId));
            }
            if (appointmentId != null) {
                conditions.add(cb.equal(sale.get("appointmentId"), appointmentId));
            }
            if (settled != null) {
                Predicate paid = cb.equal(sale.<BigDecimal>get("paid"), sale.<BigDecimal>get("total"));
                conditions.add(settled ? paid : cb.not(paid));
            }
            if (from != null || to != null) {
                conditions.add(
                        UnitFilters.inDays(sale.get("unitId"), sale.get("createdAt"), from, to, units, cb));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
