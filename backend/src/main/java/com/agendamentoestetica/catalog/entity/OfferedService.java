package com.agendamentoestetica.catalog.entity;

import com.agendamentoestetica.catalog.dto.ServiceDetails;
import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

/** Serviço do catálogo. O nome evita confusão com os serviços do Spring. */
@Entity
@Table(name = "service")
public class OfferedService extends BaseEntity {

    @Column(nullable = false)
    private UUID categoryId;

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    private String description;

    private int durationMinutes;

    private int bufferMinutes;

    @Column(nullable = false)
    private BigDecimal price;

    @Embedded
    private ServiceCosts costs;

    @ElementCollection
    @CollectionTable(name = "service_resource_type", joinColumns = @JoinColumn(name = "service_id"))
    @Column(name = "resource_type_id")
    @BatchSize(size = 100)
    private Set<UUID> resourceTypeIds = new HashSet<>();

    private boolean onlineBooking;

    @Column(nullable = false)
    private boolean active = true;

    protected OfferedService() {}

    public OfferedService(ServiceDetails details) {
        update(details);
    }

    public final void update(ServiceDetails details) {
        categoryId = details.categoryId();
        name = details.name();
        description = details.description();
        durationMinutes = details.durationMinutes();
        bufferMinutes = details.bufferMinutes();
        price = details.price();
        costs = details.costs();
        onlineBooking = details.onlineBooking();
        if (!resourceTypeIds.equals(details.resourceTypeIds())) {
            resourceTypeIds.clear();
            resourceTypeIds.addAll(details.resourceTypeIds());
        }
    }

    public ServiceDetails getDetails() {
        return new ServiceDetails(
                categoryId,
                name,
                description,
                durationMinutes,
                bufferMinutes,
                price,
                costs,
                Set.copyOf(resourceTypeIds),
                onlineBooking);
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }
}
