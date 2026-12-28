package com.agendamentoestetica.professional.entity;

import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.time.Instant;
import java.util.UUID;

/** Período sem atendimento: folga de um profissional ou, sem profissional, fechamento da unidade. */
@Entity
public class ScheduleBlock extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(updatable = false)
    private UUID professionalId;

    @Column(nullable = false, updatable = false)
    private Instant startsAt;

    @Column(nullable = false, updatable = false)
    private Instant endsAt;

    @Column(updatable = false)
    private String reason;

    protected ScheduleBlock() {}

    public ScheduleBlock(UUID unitId, UUID professionalId, Instant startsAt, Instant endsAt, String reason) {
        this.unitId = unitId;
        this.professionalId = professionalId;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.reason = reason;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public UUID getProfessionalId() {
        return professionalId;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public String getReason() {
        return reason;
    }
}
