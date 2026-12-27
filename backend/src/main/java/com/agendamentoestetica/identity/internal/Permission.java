package com.agendamentoestetica.identity.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import org.hibernate.annotations.Immutable;

/** Catálogo mantido pelas migrations, porque cada permissão corresponde a uma verificação no código. */
@Entity
@Immutable
class Permission {

    @Id
    private String code;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private boolean adminOnly;

    protected Permission() {}

    String getCode() {
        return code;
    }

    String getDescription() {
        return description;
    }

    boolean isAdminOnly() {
        return adminOnly;
    }
}
