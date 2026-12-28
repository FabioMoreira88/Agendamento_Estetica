package com.agendamentoestetica.scheduling.internal;

import com.agendamentoestetica.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.LocalDate;
import java.util.UUID;

/** Cliente que quer ser chamado se abrir uma vaga. */
@Entity
class WaitlistEntry extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private UUID clientId;

    @Column(nullable = false, updatable = false)
    private UUID serviceId;

    @Column(updatable = false)
    private UUID professionalId;

    @Column(nullable = false, updatable = false)
    private LocalDate firstDate;

    @Column(nullable = false, updatable = false)
    private LocalDate lastDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, columnDefinition = "varchar")
    private DayPeriod dayPeriod;

    @Column(updatable = false)
    private String notes;

    protected WaitlistEntry() {}

    WaitlistEntry(WaitlistDtos.CreateRequest request, String notes) {
        unitId = request.unitId();
        clientId = request.clientId();
        serviceId = request.serviceId();
        professionalId = request.professionalId();
        firstDate = request.firstDate();
        lastDate = request.lastDate();
        dayPeriod = request.dayPeriod();
        this.notes = notes;
    }

    UUID getUnitId() {
        return unitId;
    }

    UUID getClientId() {
        return clientId;
    }

    UUID getServiceId() {
        return serviceId;
    }

    UUID getProfessionalId() {
        return professionalId;
    }

    LocalDate getFirstDate() {
        return firstDate;
    }

    LocalDate getLastDate() {
        return lastDate;
    }

    DayPeriod getDayPeriod() {
        return dayPeriod;
    }

    String getNotes() {
        return notes;
    }
}
