package com.agendamentoestetica.catalog.entity;

import jakarta.persistence.Entity;

/** Tipo de sala ou equipamento que um serviço pode exigir. */
@Entity
public class ResourceType extends CatalogLabel {

    protected ResourceType() {}

    public ResourceType(String name) {
        super(name);
    }
}
