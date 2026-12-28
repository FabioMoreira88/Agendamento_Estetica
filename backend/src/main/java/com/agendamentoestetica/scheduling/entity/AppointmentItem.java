package com.agendamentoestetica.scheduling.entity;

import com.agendamentoestetica.scheduling.dto.PlannedItem;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.UuidGenerator;

/** Um serviço do agendamento, com o preço e a duração do momento da marcação. */
@Entity
public class AppointmentItem {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    private int position;

    @Column(nullable = false)
    private UUID serviceId;

    @Column(nullable = false)
    private UUID professionalId;

    @Column(nullable = false)
    private BigDecimal price;

    private int durationMinutes;

    private int bufferMinutes;

    @Column(nullable = false)
    private Instant startsAt;

    @Column(nullable = false)
    private Instant endsAt;

    @Column(nullable = false)
    private Instant busyUntil;

    private boolean occupies = true;

    @ElementCollection
    @CollectionTable(name = "appointment_item_resource", joinColumns = @JoinColumn(name = "item_id"))
    @BatchSize(size = 100)
    private Set<ReservedResource> resources = new HashSet<>();

    protected AppointmentItem() {}

    public AppointmentItem(int position, PlannedItem plan) {
        this.position = position;
        serviceId = plan.service().serviceId();
        professionalId = plan.professionalId();
        price = plan.service().price();
        durationMinutes = plan.service().durationMinutes();
        bufferMinutes = plan.service().bufferMinutes();
        startsAt = plan.startsAt();
        endsAt = plan.endsAt();
        busyUntil = plan.busyUntil();
        plan.resources().forEach((id, until) -> resources.add(new ReservedResource(id, startsAt, until, true)));
    }

    public void release() {
        occupies = false;
        Set<ReservedResource> released =
                resources.stream().map(ReservedResource::released).collect(Collectors.toSet());
        resources.clear();
        resources.addAll(released);
    }

    public UUID getServiceId() {
        return serviceId;
    }

    public UUID getProfessionalId() {
        return professionalId;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public int getBufferMinutes() {
        return bufferMinutes;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public Set<UUID> getResourceIds() {
        return resources.stream().map(ReservedResource::resourceId).collect(Collectors.toSet());
    }
}
