package com.agendamentoestetica.notifications.entity;

import com.agendamentoestetica.notifications.enums.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Immutable;

/** Aviso a um cliente. O texto fica como foi escrito, mesmo que o agendamento mude depois. */
@Entity
@Immutable
public class Notification {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID unitId;

    @Column(nullable = false)
    private UUID clientId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private NotificationType type;

    @Column(nullable = false)
    private UUID subjectId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String body;

    private Instant validUntil;

    @Column(nullable = false)
    private Instant createdAt;

    @OneToMany
    @JoinColumn(name = "notification_id", insertable = false, updatable = false)
    @OrderBy("channel")
    @BatchSize(size = 100)
    private List<NotificationDelivery> deliveries = new ArrayList<>();

    protected Notification() {}

    public UUID getId() {
        return id;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public UUID getClientId() {
        return clientId;
    }

    public NotificationType getType() {
        return type;
    }

    public UUID getSubjectId() {
        return subjectId;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public Instant getValidUntil() {
        return validUntil;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<NotificationDelivery> getDeliveries() {
        return List.copyOf(deliveries);
    }
}
