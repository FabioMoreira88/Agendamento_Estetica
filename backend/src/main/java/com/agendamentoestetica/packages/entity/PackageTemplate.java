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
import org.hibernate.annotations.BatchSize;

/** Pacote que o estabelecimento oferece. Mudar um modelo não muda os pacotes já vendidos. */
@Entity
public class PackageTemplate extends BaseEntity {

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    private int validityDays;

    private boolean active = true;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "template_id", nullable = false, updatable = false)
    @OrderBy("position")
    @BatchSize(size = 100)
    private List<TemplateItem> items = new ArrayList<>();

    public PackageTemplate() {}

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
