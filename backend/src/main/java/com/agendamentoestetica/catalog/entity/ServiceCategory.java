package com.agendamentoestetica.catalog.entity;

import jakarta.persistence.Entity;

/** Categoria de serviços, como Tratamentos faciais. */
@Entity
public class ServiceCategory extends CatalogLabel {

    protected ServiceCategory() {}

    public ServiceCategory(String name) {
        super(name);
    }
}
