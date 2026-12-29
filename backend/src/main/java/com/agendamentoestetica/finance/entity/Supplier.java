package com.agendamentoestetica.finance.entity;

import com.agendamentoestetica.shared.PhoneFormat;
import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.util.Locale;

@Entity
public class Supplier extends BaseEntity {

    @Column(nullable = false, columnDefinition = "citext")
    private String name;

    /** Só os números e, no CNPJ novo, também as letras. */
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
        this.document = withoutPunctuation(document);
        this.phone = PhoneFormat.normalize(phone);
        this.email = email;
        this.notes = notes;
    }

    /** Também serve à busca, para achar o documento com ou sem a pontuação. */
    public static String withoutPunctuation(String document) {
        return document == null ? null : document.replaceAll("[^0-9A-Za-z]", "").toUpperCase(Locale.ROOT);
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
