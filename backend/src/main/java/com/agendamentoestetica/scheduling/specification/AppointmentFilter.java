package com.agendamentoestetica.scheduling.specification;

import com.agendamentoestetica.organization.UnitFilters;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.scheduling.service.AppointmentAccess;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * @param requested verdadeiro só para os pedidos do aplicativo sem resposta
 * @param from primeiro dia, e {@code to} o último, no fuso de cada unidade
 */
public record AppointmentFilter(
        UUID unitId,
        UUID professionalId,
        UUID clientId,
        AppointmentStatus status,
        boolean requested,
        LocalDate from,
        LocalDate to) {

    public Specification<Appointment> toSpecification(AppointmentAccess.Reach reach, List<UnitSummary> units) {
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
            if (requested) {
                conditions.add(cb.isNotNull(appointment.get("requestedAt")));
            }
            if (from != null || to != null) {
                conditions.add(UnitFilters.inDays(
                        appointment.get("unitId"), appointment.get("startsAt"), from, to, units, cb));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }

    private static Predicate visible(
            Root<Appointment> appointment, CriteriaQuery<?> query, CriteriaBuilder cb, AppointmentAccess.Reach reach) {
        Predicate asStaff = UnitFilters.inScope(appointment.get("unitId"), reach.read(), cb);
        if (reach.professionalId() == null) {
            return asStaff;
        }
        return cb.or(
                asStaff,
                cb.and(
                        UnitFilters.inScope(appointment.get("unitId"), reach.own(), cb),
                        attendedBy(reach.professionalId(), appointment, query, cb)));
    }

    private static Predicate attendedBy(
            UUID professionalId, Root<Appointment> appointment, CriteriaQuery<?> query, CriteriaBuilder cb) {
        Subquery<UUID> subquery = query.subquery(UUID.class);
        var item = subquery.correlate(appointment).join("items");
        return cb.exists(subquery.select(item.get("id")).where(cb.equal(item.get("professionalId"), professionalId)));
    }
}
