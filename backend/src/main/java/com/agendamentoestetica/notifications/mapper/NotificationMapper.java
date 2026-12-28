package com.agendamentoestetica.notifications.mapper;

import com.agendamentoestetica.notifications.dto.NotificationDtos;
import com.agendamentoestetica.notifications.entity.Notification;
import com.agendamentoestetica.notifications.entity.NotificationDelivery;
import com.agendamentoestetica.notifications.enums.DeliveryStatus;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    private final UnitDirectory units;
    private final ClientDirectory clients;

    public NotificationMapper(UnitDirectory units, ClientDirectory clients) {
        this.units = units;
        this.clients = clients;
    }

    public Map<UUID, NotificationDtos.Response> toResponses(List<Notification> notifications) {
        Map<UUID, UnitSummary> unitsById =
                units.findByIds(notifications.stream().map(Notification::getUnitId).collect(Collectors.toSet()))
                        .stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        Map<UUID, String> names = clients
                .findByIds(notifications.stream().map(Notification::getClientId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ClientSummary::id, ClientSummary::name));
        Instant now = Instant.now();
        return notifications.stream()
                .map(notification -> new NotificationDtos.Response(
                        notification.getId(),
                        unitsById.get(notification.getUnitId()),
                        notification.getClientId(),
                        names.get(notification.getClientId()),
                        notification.getType(),
                        notification.getTitle(),
                        notification.getBody(),
                        notification.getCreatedAt(),
                        notification.getDeliveries().stream()
                                .map(delivery -> toResponse(delivery, notification, now))
                                .toList()))
                .collect(Collectors.toMap(NotificationDtos.Response::id, Function.identity()));
    }

    /** Só o que falhou e ainda faz sentido enviar. Com outro canal cuidando do aviso, o cliente receberia dois. */
    public static boolean isRetryable(NotificationDelivery delivery, Notification notification, Instant now) {
        return delivery.getStatus() == DeliveryStatus.FAILED
                && notification.getDeliveries().stream()
                        .allMatch(other -> other.getStatus() == DeliveryStatus.FAILED
                                || other.getStatus() == DeliveryStatus.SKIPPED)
                && (notification.getValidUntil() == null || now.isBefore(notification.getValidUntil()));
    }

    private static NotificationDtos.DeliveryResponse toResponse(
            NotificationDelivery delivery, Notification notification, Instant now) {
        return new NotificationDtos.DeliveryResponse(
                delivery.getChannel(),
                delivery.getStatus(),
                delivery.getSkipReason(),
                delivery.getNextTryAt(),
                delivery.getFinishedAt(),
                delivery.getDeliveredAt(),
                isRetryable(delivery, notification, now),
                delivery.getAttempts().stream()
                        .map(attempt ->
                                new NotificationDtos.AttemptResponse(attempt.getAttemptedAt(), attempt.getResult()))
                        .toList());
    }
}
