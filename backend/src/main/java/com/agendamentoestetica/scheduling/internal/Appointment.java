package com.agendamentoestetica.scheduling.internal;

import com.agendamentoestetica.shared.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

/** Atendimento marcado para um cliente em uma unidade, com um ou mais serviços em sequência. */
@Entity
class Appointment extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private UUID clientId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private AppointmentStatus status = AppointmentStatus.PENDING;

    @Column(nullable = false)
    private Instant startsAt;

    @Column(nullable = false)
    private Instant endsAt;

    private String notes;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "appointment_id", nullable = false, updatable = false)
    @OrderBy("position")
    @BatchSize(size = 100)
    private List<AppointmentItem> items = new ArrayList<>();

    protected Appointment() {}

    Appointment(UUID unitId, UUID clientId, Plan plan, String notes) {
        this.unitId = unitId;
        this.clientId = clientId;
        this.notes = notes;
        setPlan(plan);
    }

    /** Ao remarcar, chame {@link #clearItems} e grave antes, para que o horário antigo não conflite com o novo. */
    final void setPlan(Plan plan) {
        startsAt = plan.startsAt();
        endsAt = plan.endsAt();
        for (PlannedItem item : plan.items()) {
            items.add(new AppointmentItem(items.size(), item));
        }
    }

    void clearItems() {
        items.clear();
    }

    void changeStatus(AppointmentStatus status) {
        this.status = status;
        if (!status.occupiesTime()) {
            items.forEach(AppointmentItem::release);
        }
    }

    void setNotes(String notes) {
        this.notes = notes;
    }

    boolean isAttendedBy(UUID professionalId) {
        return items.stream().anyMatch(item -> item.getProfessionalId().equals(professionalId));
    }

    BigDecimal getTotalPrice() {
        return items.stream().map(AppointmentItem::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    UUID getUnitId() {
        return unitId;
    }

    UUID getClientId() {
        return clientId;
    }

    AppointmentStatus getStatus() {
        return status;
    }

    Instant getStartsAt() {
        return startsAt;
    }

    Instant getEndsAt() {
        return endsAt;
    }

    String getNotes() {
        return notes;
    }

    List<AppointmentItem> getItems() {
        return List.copyOf(items);
    }
}
