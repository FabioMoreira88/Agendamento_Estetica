package com.agendamentoestetica.professional.entity;

import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

/** Meta mensal de um profissional em uma unidade. Vale do mês em que começa até a próxima meta. */
@Entity
public class ProfessionalGoal extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private UUID professionalId;

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private LocalDate startsOn;

    private BigDecimal revenue;

    private Integer appointments;

    protected ProfessionalGoal() {}

    public ProfessionalGoal(UUID professionalId, UUID unitId, YearMonth month) {
        this.professionalId = professionalId;
        this.unitId = unitId;
        this.startsOn = month.atDay(1);
    }

    /** Os dois nulos encerram a meta a partir deste mês. */
    public void change(BigDecimal revenue, Integer appointments) {
        this.revenue = revenue;
        this.appointments = appointments;
    }

    public LocalDate getStartsOn() {
        return startsOn;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public Integer getAppointments() {
        return appointments;
    }
}
