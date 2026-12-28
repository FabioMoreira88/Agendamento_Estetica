package com.agendamentoestetica.catalog.internal;

import jakarta.persistence.Entity;

/** Categoria de serviços, como Tratamentos faciais. */
@Entity
class ServiceCategory extends CatalogLabel {

    protected ServiceCategory() {}

    ServiceCategory(String name) {
        super(name);
    }
}
