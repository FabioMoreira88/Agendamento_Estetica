package com.agendamentoestetica.catalog.entity;

import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.util.UUID;

/** Sala ou equipamento de uma unidade, usado por um atendimento de cada vez. */
@Entity
public class Resource extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resource_type_id")
    private ResourceType type;

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    @Column(nullable = false)
    private boolean active = true;

    protected Resource() {}

    public Resource(UUID unitId, ResourceType type, String name) {
        this.unitId = unitId;
        this.type = type;
        this.name = name;
    }

    public void update(String name, boolean active) {
        this.name = name;
        this.active = active;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public ResourceType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }
}
