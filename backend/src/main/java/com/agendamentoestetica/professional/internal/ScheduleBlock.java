package com.agendamentoestetica.professional.internal;

import com.agendamentoestetica.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.time.Instant;
import java.util.UUID;

/** Período sem atendimento: folga de um profissional ou, sem profissional, fechamento da unidade. */
@Entity
class ScheduleBlock extends BaseEntity {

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

    ScheduleBlock(UUID unitId, UUID professionalId, Instant startsAt, Instant endsAt, String reason) {
        this.unitId = unitId;
        this.professionalId = professionalId;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.reason = reason;
    }

    UUID getUnitId() {
        return unitId;
    }

    UUID getProfessionalId() {
        return professionalId;
    }

    Instant getStartsAt() {
        return startsAt;
    }

    Instant getEndsAt() {
        return endsAt;
    }

    String getReason() {
        return reason;
    }
}
