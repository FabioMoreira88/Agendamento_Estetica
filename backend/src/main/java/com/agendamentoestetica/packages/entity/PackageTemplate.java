package com.agendamentoestetica.packages.entity;

import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

/** Pacote que uma unidade oferece. Mudar um modelo não muda os pacotes já vendidos. */
@Entity
public class PackageTemplate extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    private int validityDays;

    private boolean active = true;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "template_id", nullable = false, updatable = false)
    @OrderBy("position")
    @BatchSize(size = 100)
    private List<TemplateItem> items = new ArrayList<>();

    protected PackageTemplate() {}

    public PackageTemplate(UUID unitId) {
        this.unitId = unitId;
    }

    public void update(String name, int validityDays, List<TemplateItem> items) {
        this.name = name;
        this.validityDays = validityDays;
        this.items.clear();
        this.items.addAll(items);
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public BigDecimal getPrice() {
        return items.stream().map(TemplateItem::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public UUID getUnitId() {
        return unitId;
    }

    public String getName() {
        return name;
    }

    public int getValidityDays() {
        return validityDays;
    }

    public boolean isActive() {
        return active;
    }

    public List<TemplateItem> getItems() {
        return List.copyOf(items);
    }
}
