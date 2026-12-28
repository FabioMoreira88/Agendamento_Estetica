package com.agendamentoestetica.catalog.internal;

import jakarta.persistence.Entity;

/** Tipo de sala ou equipamento que um serviço pode exigir. */
@Entity
class ResourceType extends CatalogLabel {

    protected ResourceType() {}

    ResourceType(String name) {
        super(name);
    }
}
