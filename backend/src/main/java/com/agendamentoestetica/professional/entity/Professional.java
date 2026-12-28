package com.agendamentoestetica.professional.entity;

import com.agendamentoestetica.professional.dto.ProfessionalDetails;
import com.agendamentoestetica.professional.enums.ProfessionalBond;
import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

@Entity
public class Professional extends BaseEntity {

    @Column(nullable = false)
    private String name;

    private String phone;

    private String email;

    private String specialties;

    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private ProfessionalBond bond;

    @ElementCollection
    @CollectionTable(name = "professional_unit", joinColumns = @JoinColumn(name = "professional_id"))
    @Column(name = "unit_id")
    @BatchSize(size = 100)
    private Set<UUID> unitIds = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "professional_service", joinColumns = @JoinColumn(name = "professional_id"))
    @Column(name = "service_id")
    @BatchSize(size = 100)
    private Set<UUID> serviceIds = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "work_schedule", joinColumns = @JoinColumn(name = "professional_id"))
    @BatchSize(size = 100)
    private Set<WorkPeriod> schedule = new HashSet<>();

    @Column(nullable = false)
    private boolean active = true;

    protected Professional() {}

    public Professional(ProfessionalDetails details) {
        update(details);
    }

    /** Sair de uma unidade apaga os horários de trabalho nela. */
    public final void update(ProfessionalDetails details) {
        name = details.name();
        phone = details.phone();
        email = details.email();
        specialties = details.specialties();
        userId = details.userId();
        bond = details.bond();
        replace(unitIds, details.unitIds());
        replace(serviceIds, details.serviceIds());
        schedule.removeIf(period -> !unitIds.contains(period.unitId()));
    }

    public void setSchedule(UUID unitId, Set<WorkPeriod> periods) {
        schedule.removeIf(period -> period.unitId().equals(unitId) && !periods.contains(period));
        schedule.addAll(periods);
    }

    private static void replace(Set<UUID> current, Set<UUID> next) {
        current.retainAll(next);
        current.addAll(next);
    }

    public ProfessionalDetails getDetails() {
        return new ProfessionalDetails(
                name, phone, email, specialties, userId, bond, Set.copyOf(unitIds), Set.copyOf(serviceIds));
    }

    public List<WorkPeriod> getSchedule() {
        return schedule.stream().sorted(WorkPeriod.BY_TIME).toList();
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public ProfessionalBond getBond() {
        return bond;
    }

    public boolean isActive() {
        return active;
    }
}
