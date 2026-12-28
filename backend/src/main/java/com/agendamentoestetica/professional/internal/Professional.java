package com.agendamentoestetica.professional.internal;

import com.agendamentoestetica.shared.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

@Entity
class Professional extends BaseEntity {

    @Column(nullable = false)
    private String name;

    private String phone;

    private String email;

    private String specialties;

    private UUID userId;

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

    Professional(ProfessionalDetails details) {
        update(details);
    }

    /** Sair de uma unidade apaga os horários de trabalho nela. */
    final void update(ProfessionalDetails details) {
        name = details.name();
        phone = details.phone();
        email = details.email();
        specialties = details.specialties();
        userId = details.userId();
        replace(unitIds, details.unitIds());
        replace(serviceIds, details.serviceIds());
        schedule.removeIf(period -> !unitIds.contains(period.unitId()));
    }

    void setSchedule(UUID unitId, Set<WorkPeriod> periods) {
        schedule.removeIf(period -> period.unitId().equals(unitId) && !periods.contains(period));
        schedule.addAll(periods);
    }

    private static void replace(Set<UUID> current, Set<UUID> next) {
        current.retainAll(next);
        current.addAll(next);
    }

    ProfessionalDetails getDetails() {
        return new ProfessionalDetails(
                name, phone, email, specialties, userId, Set.copyOf(unitIds), Set.copyOf(serviceIds));
    }

    List<WorkPeriod> getSchedule() {
        return schedule.stream().sorted(WorkPeriod.BY_TIME).toList();
    }

    void setActive(boolean active) {
        this.active = active;
    }

    String getName() {
        return name;
    }

    boolean isActive() {
        return active;
    }
}
