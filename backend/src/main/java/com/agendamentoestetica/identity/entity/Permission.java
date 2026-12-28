package com.agendamentoestetica.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import org.hibernate.annotations.Immutable;

/** Catálogo mantido pelas migrations, porque cada permissão corresponde a uma verificação no código. */
@Entity
@Immutable
public class Permission {

    @Id
    private String code;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private boolean adminOnly;

    protected Permission() {}

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public boolean isAdminOnly() {
        return adminOnly;
    }
}
