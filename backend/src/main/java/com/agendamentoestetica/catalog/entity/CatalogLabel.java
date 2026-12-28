package com.agendamentoestetica.catalog.entity;

import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

/** Classificação criada pelo estabelecimento, que só tem nome. */
@MappedSuperclass
public abstract class CatalogLabel extends BaseEntity {

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    @Column(nullable = false)
    private boolean active = true;

    protected CatalogLabel() {}

    protected CatalogLabel(String name) {
        this.name = name;
    }

    public void update(String name, boolean active) {
        this.name = name;
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }
}
