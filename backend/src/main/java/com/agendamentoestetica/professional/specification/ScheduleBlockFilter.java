package com.agendamentoestetica.professional.specification;

import com.agendamentoestetica.professional.entity.ScheduleBlock;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * Bloqueios que tocam o período entre {@code from} e {@code to}.
 *
 * @param professionalUnits unidades do profissional procurado, cujos fechamentos também valem para ele
 */
public record ScheduleBlockFilter(
        UUID unitId, UUID professionalId, Set<UUID> professionalUnits, Instant from, Instant to) {

    public Specification<ScheduleBlock> toSpecification(UnitScope scope) {
        return (block, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (!scope.everywhere()) {
                conditions.add(block.get("unitId").in(scope.unitIds()));
            }
            if (unitId != null) {
                conditions.add(cb.equal(block.get("unitId"), unitId));
            }
            if (professionalId != null) {
                conditions.add(cb.or(
                        cb.equal(block.get("professionalId"), professionalId),
                        cb.and(
                                cb.isNull(block.get("professionalId")),
                                block.get("unitId").in(professionalUnits))));
            }
            if (from != null) {
                conditions.add(cb.greaterThan(block.get("endsAt"), from));
            }
            if (to != null) {
                conditions.add(cb.lessThan(block.get("startsAt"), to));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
