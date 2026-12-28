package com.agendamentoestetica.finance.entity;

import com.agendamentoestetica.finance.enums.ExpenseKind;
import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Entity
public class ExpenseCategory extends BaseEntity {

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private ExpenseKind kind;

    @Column(nullable = false)
    private boolean active = true;

    protected ExpenseCategory() {}

    public ExpenseCategory(String name, ExpenseKind kind) {
        this.name = name;
        this.kind = kind;
    }

    public void update(String name, ExpenseKind kind, boolean active) {
        this.name = name;
        this.kind = kind;
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public ExpenseKind getKind() {
        return kind;
    }

    public boolean isActive() {
        return active;
    }
}
