package com.agendamentoestetica.organization;

import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Condições de consulta para registros que pertencem a uma unidade. */
public final class UnitFilters {

    private UnitFilters() {}

    public static Predicate inScope(Path<UUID> unitId, UnitScope scope, CriteriaBuilder cb) {
        if (scope.everywhere()) {
            return cb.conjunction();
        }
        return scope.isEmpty() ? cb.disjunction() : unitId.in(scope.unitIds());
    }

    /**
     * O mesmo dia começa em instantes diferentes conforme o fuso da unidade.
     *
     * @param from primeiro dia, ou nulo
     * @param to último dia, ou nulo
     */
    public static Predicate inDays(
            Path<UUID> unitId,
            Path<Instant> instant,
            LocalDate from,
            LocalDate to,
            List<UnitSummary> units,
            CriteriaBuilder cb) {
        Map<String, List<UUID>> unitsByZone = units.stream()
                .collect(Collectors.groupingBy(
                        UnitSummary::timeZone, Collectors.mapping(UnitSummary::id, Collectors.toList())));
        List<Predicate> zones = new ArrayList<>();
        unitsByZone.forEach((id, unitIds) -> {
            ZoneId zone = ZoneId.of(id);
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(unitId.in(unitIds));
            if (from != null) {
                conditions.add(
                        cb.greaterThanOrEqualTo(instant, from.atStartOfDay(zone).toInstant()));
            }
            if (to != null) {
                conditions.add(
                        cb.lessThan(instant, to.plusDays(1).atStartOfDay(zone).toInstant()));
            }
            zones.add(cb.and(conditions.toArray(Predicate[]::new)));
        });
        return cb.or(zones.toArray(Predicate[]::new));
    }
}
