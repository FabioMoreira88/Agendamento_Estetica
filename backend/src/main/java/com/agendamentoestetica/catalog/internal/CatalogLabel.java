package com.agendamentoestetica.catalog.internal;

import com.agendamentoestetica.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

/** Classificação criada pelo estabelecimento, que só tem nome. */
@MappedSuperclass
abstract class CatalogLabel extends BaseEntity {

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    @Column(nullable = false)
    private boolean active = true;

    protected CatalogLabel() {}

    protected CatalogLabel(String name) {
        this.name = name;
    }

    void update(String name, boolean active) {
        this.name = name;
        this.active = active;
    }

    String getName() {
        return name;
    }

    boolean isActive() {
        return active;
    }
}
