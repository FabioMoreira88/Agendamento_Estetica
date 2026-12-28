package com.agendamentoestetica.scheduling.entity;

import com.agendamentoestetica.scheduling.dto.Plan;
import com.agendamentoestetica.scheduling.dto.PlannedItem;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.shared.entity.BaseEntity;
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
public class Appointment extends BaseEntity {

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

    public Appointment(UUID unitId, UUID clientId, Plan plan, String notes) {
        this.unitId = unitId;
        this.clientId = clientId;
        this.notes = notes;
        setPlan(plan);
    }

    /** Ao remarcar, chame {@link #clearItems} e grave antes, para que o horário antigo não conflite com o novo. */
    public final void setPlan(Plan plan) {
        startsAt = plan.startsAt();
        endsAt = plan.endsAt();
        for (PlannedItem item : plan.items()) {
            items.add(new AppointmentItem(items.size(), item));
        }
    }

    public void clearItems() {
        items.clear();
    }

    public void changeStatus(AppointmentStatus status) {
        this.status = status;
        if (!status.occupiesTime()) {
            items.forEach(AppointmentItem::release);
        }
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isAttendedBy(UUID professionalId) {
        return items.stream().anyMatch(item -> item.getProfessionalId().equals(professionalId));
    }

    public BigDecimal getTotalPrice() {
        return items.stream().map(AppointmentItem::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public UUID getUnitId() {
        return unitId;
    }

    public UUID getClientId() {
        return clientId;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public String getNotes() {
        return notes;
    }

    public List<AppointmentItem> getItems() {
        return List.copyOf(items);
    }
}
