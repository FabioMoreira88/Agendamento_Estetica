package com.agendamentoestetica.notifications.specification;

import com.agendamentoestetica.notifications.entity.Notification;
import com.agendamentoestetica.notifications.entity.NotificationDelivery;
import com.agendamentoestetica.notifications.enums.DeliveryStatus;
import com.agendamentoestetica.notifications.enums.NotificationType;
import com.agendamentoestetica.notifications.enums.SkipReason;
import com.agendamentoestetica.organization.UnitFilters;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public record NotificationFilter(
        UUID unitId, UUID clientId, NotificationType type, DeliveryStatus status, LocalDate from, LocalDate to) {

    public Specification<Notification> toSpecification(UnitScope scope, List<UnitSummary> units) {
        return (notification, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(UnitFilters.inScope(notification.get("unitId"), scope, cb));
            if (unitId != null) {
                conditions.add(cb.equal(notification.get("unitId"), unitId));
            }
            if (clientId != null) {
                conditions.add(cb.equal(notification.get("clientId"), clientId));
            }
            if (type != null) {
                conditions.add(cb.equal(notification.get("type"), type));
            }
            if (status != null) {
                Subquery<Integer> deliveries = query.subquery(Integer.class);
                Root<NotificationDelivery> delivery = deliveries.from(NotificationDelivery.class);
                conditions.add(cb.exists(deliveries
                        .select(cb.literal(1))
                        .where(
                                cb.equal(delivery.get("notificationId"), notification.get("id")),
                                cb.equal(delivery.get("status"), status),
                                // Quem procura o que não foi enviado não quer ver o canal de reserva.
                                cb.or(
                                        cb.isNull(delivery.get("skipReason")),
                                        cb.notEqual(delivery.get("skipReason"), SkipReason.OTHER_CHANNEL)))));
            }
            if (from != null || to != null) {
                conditions.add(UnitFilters.inDays(
                        notification.get("unitId"), notification.get("createdAt"), from, to, units, cb));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
