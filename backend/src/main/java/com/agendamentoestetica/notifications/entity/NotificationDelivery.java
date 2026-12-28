package com.agendamentoestetica.notifications.entity;

import com.agendamentoestetica.notifications.enums.AttemptResult;
import com.agendamentoestetica.notifications.enums.Channel;
import com.agendamentoestetica.notifications.enums.DeliveryStatus;
import com.agendamentoestetica.notifications.enums.SkipReason;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

/** Envio de um aviso por um canal, com todas as tentativas. */
@Entity
public class NotificationDelivery {

    /** Quanto esperar depois de cada falha. Quando acabam, o envio é dado como falho. */
    private static final List<Duration> WAITS =
            List.of(Duration.ofMinutes(1), Duration.ofMinutes(10), Duration.ofHours(1), Duration.ofHours(4));

    @Id
    private UUID id;

    @Column(name = "notification_id", nullable = false, updatable = false)
    private UUID notificationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, columnDefinition = "varchar")
    private Channel channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private DeliveryStatus status;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar")
    private SkipReason skipReason;

    /** Falhas desde a criação ou desde que alguém pediu o reenvio. */
    @Column(nullable = false)
    private int tries;

    private Instant nextTryAt;

    private Instant claimedAt;

    private Instant finishedAt;

    private Instant deliveredAt;

    @OneToMany(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "delivery_id", nullable = false, updatable = false)
    @OrderBy("attemptedAt, id")
    @BatchSize(size = 100)
    private List<NotificationAttempt> attempts = new ArrayList<>();

    protected NotificationDelivery() {}

    /** Reserva o envio, para que nenhum outro processo o faça ao mesmo tempo. */
    public void claim(Instant now) {
        change(DeliveryStatus.SENDING, null);
        claimedAt = now;
    }

    public void skip(SkipReason reason, Instant now) {
        change(DeliveryStatus.SKIPPED, now);
        skipReason = reason;
    }

    public void finish(AttemptResult result, Instant now) {
        attempts.add(new NotificationAttempt(result, now));
        switch (result) {
            case SENT -> change(DeliveryStatus.SENT, now);
            case ADDRESS_REJECTED, ACCOUNT_REFUSED, TEXT_NOT_APPROVED, INTERRUPTED ->
                change(DeliveryStatus.FAILED, now);
            case NOT_AUTHENTICATED, UNAVAILABLE -> {
                if (tries < WAITS.size()) {
                    change(DeliveryStatus.PENDING, null);
                    nextTryAt = now.plus(WAITS.get(tries));
                    tries++;
                } else {
                    change(DeliveryStatus.FAILED, now);
                }
            }
        }
    }

    /** Chegou ao aparelho, então não há mais o que tentar, mesmo que o envio tivesse sido dado como falho. */
    public void confirm(Instant now) {
        if (deliveredAt == null && status != DeliveryStatus.SKIPPED) {
            change(DeliveryStatus.SENT, now);
            deliveredAt = now;
        }
    }

    /** O serviço tinha aceitado, mas depois avisou que não conseguiu entregar. */
    public void reject(AttemptResult result, Instant now) {
        attempts.add(new NotificationAttempt(result, now));
        change(DeliveryStatus.FAILED, now);
    }

    public boolean isDelivered() {
        return deliveredAt != null;
    }

    /** Volta para a fila, a pedido de alguém ou porque o outro canal falhou. */
    public void retry(Instant now) {
        change(DeliveryStatus.PENDING, null);
        tries = 0;
        nextTryAt = now;
    }

    private void change(DeliveryStatus next, Instant finished) {
        status = next;
        finishedAt = finished;
        skipReason = null;
        nextTryAt = null;
        claimedAt = null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getNotificationId() {
        return notificationId;
    }

    public Channel getChannel() {
        return channel;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public SkipReason getSkipReason() {
        return skipReason;
    }

    public Instant getNextTryAt() {
        return nextTryAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public List<NotificationAttempt> getAttempts() {
        return List.copyOf(attempts);
    }
}
