package com.agendamentoestetica.finance.entity;

import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class Supplier extends BaseEntity {

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    private String document;

    private String phone;

    private String email;

    private String notes;

    @Column(nullable = false)
    private boolean active = true;

    protected Supplier() {}

    public Supplier(String name) {
        this.name = name;
    }

    public void update(String name, String document, String phone, String email, String notes) {
        this.name = name;
        this.document = document;
        this.phone = phone;
        this.email = email;
        this.notes = notes;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public String getDocument() {
        return document;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getNotes() {
        return notes;
    }

    public boolean isActive() {
        return active;
    }
}
