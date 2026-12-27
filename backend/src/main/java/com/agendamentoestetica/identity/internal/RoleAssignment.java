package com.agendamentoestetica.identity.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Perfil de um usuário em uma unidade, ou em todas quando {@code unitId} é nulo. */
@Entity
class RoleAssignment {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_code", nullable = false, columnDefinition = "varchar")
    private RoleCode role;

    private UUID unitId;

    protected RoleAssignment() {}

    RoleAssignment(UUID userId, RoleCode role, UUID unitId) {
        this.userId = userId;
        this.role = role;
        this.unitId = unitId;
    }

    UUID getUserId() {
        return userId;
    }

    RoleCode getRole() {
        return role;
    }

    UUID getUnitId() {
        return unitId;
    }
}
