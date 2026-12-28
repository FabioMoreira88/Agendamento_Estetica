package com.agendamentoestetica.stock.entity;

import com.agendamentoestetica.shared.entity.BaseEntity;
import com.agendamentoestetica.stock.enums.MeasureUnit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;

@Entity
public class Product extends BaseEntity {

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private ProductCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private MeasureUnit measure;

    @Column(nullable = false)
    private boolean tracksLots;

    @Column(nullable = false)
    private boolean active = true;

    protected Product() {}

    public Product(String name, ProductCategory category, MeasureUnit measure, boolean tracksLots) {
        update(name, category, measure, tracksLots);
    }

    public final void update(String name, ProductCategory category, MeasureUnit measure, boolean tracksLots) {
        this.name = name;
        this.category = category;
        this.measure = measure;
        this.tracksLots = tracksLots;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public MeasureUnit getMeasure() {
        return measure;
    }

    public boolean tracksLots() {
        return tracksLots;
    }

    public boolean isActive() {
        return active;
    }
}
