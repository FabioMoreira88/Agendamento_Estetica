package com.agendamentoestetica.notifications.service;

import com.agendamentoestetica.notifications.entity.Notification;
import com.agendamentoestetica.notifications.entity.NotificationDelivery;
import com.agendamentoestetica.notifications.enums.AttemptResult;
import com.agendamentoestetica.notifications.enums.SkipReason;
import com.agendamentoestetica.notifications.repository.NotificationDeliveryRepository;
import com.agendamentoestetica.notifications.repository.NotificationRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cada passo do envio grava em uma transação própria, para que nenhuma fique aberta durante a conversa pela rede. */
@Service
@Transactional
public class DeliveryQueue {

    /** Muito mais do que qualquer envio leva. */
    private static final Duration LONGEST_SEND = Duration.ofMinutes(10);

    private final NotificationDeliveryRepository deliveries;
    private final NotificationRepository notifications;

    public DeliveryQueue(NotificationDeliveryRepository deliveries, NotificationRepository notifications) {
        this.deliveries = deliveries;
        this.notifications = notifications;
    }

    public record Claimed(NotificationDelivery delivery, Notification notification) {}

    /** Reserva o próximo envio. Vazio quando não há mais nenhum na vez. */
    public Optional<Claimed> claimNext(Instant now) {
        while (true) {
            NotificationDelivery next = deliveries.findNextForChange(now).orElse(null);
            if (next == null) {
                return Optional.empty();
            }
            Notification notification =
                    notifications.findById(next.getNotificationId()).orElseThrow();
            if (notification.getValidUntil() == null || now.isBefore(notification.getValidUntil())) {
                next.claim(now);
                return Optional.of(new Claimed(next, notification));
            }
            next.skip(SkipReason.EXPIRED, now);
            deliveries.flush();
        }
    }

    public void finish(UUID deliveryId, AttemptResult result) {
        deliveries.findForChange(deliveryId).orElseThrow().finish(result, Instant.now());
    }

    public void skip(UUID deliveryId, SkipReason reason) {
        deliveries.findForChange(deliveryId).orElseThrow().skip(reason, Instant.now());
    }

    public void closeInterrupted(Instant now) {
        deliveries
                .findInterruptedForChange(now.minus(LONGEST_SEND))
                .forEach(delivery -> delivery.finish(AttemptResult.INTERRUPTED, now));
    }
}
