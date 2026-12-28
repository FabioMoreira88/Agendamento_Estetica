package com.agendamentoestetica.stock.entity;

import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class ProductCategory extends BaseEntity {

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    @Column(nullable = false)
    private boolean active = true;

    protected ProductCategory() {}

    public ProductCategory(String name) {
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
