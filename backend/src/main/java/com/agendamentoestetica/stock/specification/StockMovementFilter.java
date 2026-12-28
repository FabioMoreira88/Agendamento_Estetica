package com.agendamentoestetica.stock.specification;

import com.agendamentoestetica.organization.UnitFilters;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.stock.entity.StockMovement;
import com.agendamentoestetica.stock.entity.StockOperation;
import com.agendamentoestetica.stock.enums.StockOperationKind;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public record StockMovementFilter(
        UUID unitId, UUID productId, StockOperationKind kind, LocalDate from, LocalDate to) {

    public Specification<StockMovement> toSpecification(UnitScope scope) {
        return (movement, query, cb) -> {
            Path<StockOperation> operation = movement.get("operation");
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(UnitFilters.inScope(operation.get("unitId"), scope, cb));
            if (unitId != null) {
                conditions.add(cb.equal(operation.get("unitId"), unitId));
            }
            if (productId != null) {
                conditions.add(cb.equal(movement.get("balance").get("product").get("id"), productId));
            }
            if (kind != null) {
                conditions.add(cb.equal(operation.get("kind"), kind));
            }
            if (from != null) {
                conditions.add(cb.greaterThanOrEqualTo(operation.get("happenedOn"), from));
            }
            if (to != null) {
                conditions.add(cb.lessThanOrEqualTo(operation.get("happenedOn"), to));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
