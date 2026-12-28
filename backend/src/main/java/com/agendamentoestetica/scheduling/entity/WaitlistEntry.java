package com.agendamentoestetica.scheduling.entity;

import com.agendamentoestetica.scheduling.dto.WaitlistDtos;
import com.agendamentoestetica.scheduling.enums.DayPeriod;
import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.LocalDate;
import java.util.UUID;

/** Cliente que quer ser chamado se abrir uma vaga. */
@Entity
public class WaitlistEntry extends BaseEntity {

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

    public WaitlistEntry(WaitlistDtos.CreateRequest request, String notes) {
        unitId = request.unitId();
        clientId = request.clientId();
        serviceId = request.serviceId();
        professionalId = request.professionalId();
        firstDate = request.firstDate();
        lastDate = request.lastDate();
        dayPeriod = request.dayPeriod();
        this.notes = notes;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public UUID getClientId() {
        return clientId;
    }

    public UUID getServiceId() {
        return serviceId;
    }

    public UUID getProfessionalId() {
        return professionalId;
    }

    public LocalDate getFirstDate() {
        return firstDate;
    }

    public LocalDate getLastDate() {
        return lastDate;
    }

    public DayPeriod getDayPeriod() {
        return dayPeriod;
    }

    public String getNotes() {
        return notes;
    }
}
