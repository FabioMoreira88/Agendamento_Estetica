package com.agendamentoestetica.scheduling.internal;

import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.jpa.domain.Specification;

/** @param from primeiro dia, e {@code to} o último, no fuso de cada unidade */
record AppointmentFilter(
        UUID unitId, UUID professionalId, UUID clientId, AppointmentStatus status, LocalDate from, LocalDate to) {

    Specification<Appointment> toSpecification(AppointmentAccess.Reach reach, List<UnitSummary> units) {
        return (appointment, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(visible(appointment, query, cb, reach));
            if (unitId != null) {
                conditions.add(cb.equal(appointment.get("unitId"), unitId));
            }
            if (professionalId != null) {
                conditions.add(attendedBy(professionalId, appointment, query, cb));
            }
            if (clientId != null) {
                conditions.add(cb.equal(appointment.get("clientId"), clientId));
            }
            if (status != null) {
                conditions.add(cb.equal(appointment.get("status"), status));
            }
            if (from != null || to != null) {
                conditions.add(inDays(appointment, cb, units));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }

    private static Predicate visible(
            Root<Appointment> appointment, CriteriaQuery<?> query, CriteriaBuilder cb, AppointmentAccess.Reach reach) {
        Predicate asStaff = inScope(appointment, cb, reach.read());
        if (reach.professionalId() == null) {
            return asStaff;
        }
        return cb.or(
                asStaff,
                cb.and(
                        inScope(appointment, cb, reach.own()),
                        attendedBy(reach.professionalId(), appointment, query, cb)));
    }

    private static Predicate inScope(Root<Appointment> appointment, CriteriaBuilder cb, UnitScope scope) {
        if (scope.everywhere()) {
            return cb.conjunction();
        }
        return scope.isEmpty() ? cb.disjunction() : appointment.get("unitId").in(scope.unitIds());
    }

    private static Predicate attendedBy(
            UUID professionalId, Root<Appointment> appointment, CriteriaQuery<?> query, CriteriaBuilder cb) {
        Subquery<UUID> subquery = query.subquery(UUID.class);
        var item = subquery.correlate(appointment).join("items");
        return cb.exists(subquery.select(item.get("id")).where(cb.equal(item.get("professionalId"), professionalId)));
    }

    /** O mesmo dia começa em instantes diferentes conforme o fuso da unidade. */
    private Predicate inDays(Root<Appointment> appointment, CriteriaBuilder cb, List<UnitSummary> units) {
        Map<String, List<UUID>> unitsByZone = units.stream()
                .collect(Collectors.groupingBy(
                        UnitSummary::timeZone, Collectors.mapping(UnitSummary::id, Collectors.toList())));
        List<Predicate> zones = new ArrayList<>();
        unitsByZone.forEach((id, unitIds) -> {
            ZoneId zone = ZoneId.of(id);
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(appointment.get("unitId").in(unitIds));
            if (from != null) {
                conditions.add(cb.greaterThanOrEqualTo(
                        appointment.get("startsAt"), from.atStartOfDay(zone).toInstant()));
            }
            if (to != null) {
                conditions.add(cb.lessThan(
                        appointment.get("startsAt"),
                        to.plusDays(1).atStartOfDay(zone).toInstant()));
            }
            zones.add(cb.and(conditions.toArray(Predicate[]::new)));
        });
        return cb.or(zones.toArray(Predicate[]::new));
    }
}
