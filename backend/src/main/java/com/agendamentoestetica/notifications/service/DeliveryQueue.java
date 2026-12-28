package com.agendamentoestetica.notifications.service;

import com.agendamentoestetica.notifications.entity.Notification;
import com.agendamentoestetica.notifications.entity.NotificationDelivery;
import com.agendamentoestetica.notifications.enums.AttemptResult;
import com.agendamentoestetica.notifications.enums.DeliveryStatus;
import com.agendamentoestetica.notifications.enums.SkipReason;
import com.agendamentoestetica.notifications.repository.NotificationDeliveryRepository;
import com.agendamentoestetica.notifications.repository.NotificationRepository;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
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
        NotificationDelivery delivery = deliveries.findForChange(deliveryId).orElseThrow();
        delivery.finish(result, Instant.now());
        passOn(delivery, result);
    }

    public void skip(UUID deliveryId, SkipReason reason) {
        NotificationDelivery delivery = deliveries.findForChange(deliveryId).orElseThrow();
        delivery.skip(reason, Instant.now());
        startNext(delivery);
    }

    /** O canal avisou que o cliente recebeu. */
    public void confirm(UUID deliveryId) {
        findFinished(deliveryId).ifPresent(delivery -> delivery.confirm(Instant.now()));
    }

    /** O canal avisou que não conseguiu entregar o que tinha aceitado. */
    public void reject(UUID deliveryId, AttemptResult result) {
        findFinished(deliveryId)
                .filter(delivery -> delivery.getStatus() == DeliveryStatus.SENT && !delivery.isDelivered())
                .ifPresent(delivery -> {
                    delivery.reject(result, Instant.now());
                    passOn(delivery, result);
                });
    }

    /** O aviso do canal pode chegar antes de o próprio envio ser gravado. Com a recusa, o canal repete a chamada. */
    private Optional<NotificationDelivery> findFinished(UUID deliveryId) {
        Optional<NotificationDelivery> found = deliveries.findForChange(deliveryId);
        if (found.filter(delivery -> delivery.getStatus() == DeliveryStatus.SENDING).isPresent()) {
            throw ApiException.conflict("O envio ainda não terminou.");
        }
        return found;
    }

    /** Quando um canal falha de vez, o próximo assume. Se o cliente pode ter recebido, não. */
    private void passOn(NotificationDelivery failed, AttemptResult result) {
        if (failed.getStatus() != DeliveryStatus.FAILED || result == AttemptResult.INTERRUPTED) {
            return;
        }
        startNext(failed);
    }

    private void startNext(NotificationDelivery stopped) {
        deliveries.findByNotificationForChange(stopped.getNotificationId()).stream()
                .filter(delivery -> delivery.getSkipReason() == SkipReason.OTHER_CHANNEL)
                .min(Comparator.comparing(NotificationDelivery::getChannel))
                .ifPresent(next -> next.retry(Instant.now()));
    }

    public void closeInterrupted(Instant now) {
        deliveries
                .findInterruptedForChange(now.minus(LONGEST_SEND))
                .forEach(delivery -> delivery.finish(AttemptResult.INTERRUPTED, now));
    }
}
