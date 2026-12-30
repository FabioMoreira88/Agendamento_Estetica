package com.agendamentoestetica.scheduling.entity;

import com.agendamentoestetica.scheduling.enums.AppointmentEventType;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.scheduling.enums.CancelledBy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Situação e horário do agendamento depois de uma mudança. */
@Entity
@Table(name = "appointment_history")
public class AppointmentEvent {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID appointmentId;

    @Column(nullable = false)
    private Instant occurredAt;

    private UUID actorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event", nullable = false, columnDefinition = "varchar")
    private AppointmentEventType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private AppointmentStatus status;

    @Column(nullable = false)
    private Instant startsAt;

    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar")
    private CancelledBy cancelledBy;

    protected AppointmentEvent() {}

    public AppointmentEvent(
            Appointment appointment, UUID actorId, AppointmentEventType type, String reason, CancelledBy cancelledBy) {
        appointmentId = appointment.getId();
        occurredAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.actorId = actorId;
        this.type = type;
        status = appointment.getStatus();
        startsAt = appointment.getStartsAt();
        this.reason = reason;
        this.cancelledBy = cancelledBy;
    }

    public UUID getAppointmentId() {
        return appointmentId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public UUID getActorId() {
        return actorId;
    }

    public AppointmentEventType getType() {
        return type;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public String getReason() {
        return reason;
    }

    public CancelledBy getCancelledBy() {
        return cancelledBy;
    }
}
