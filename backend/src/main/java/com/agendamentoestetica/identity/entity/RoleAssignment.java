package com.agendamentoestetica.identity.entity;

import com.agendamentoestetica.identity.enums.RoleCode;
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
public class RoleAssignment {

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

    public RoleAssignment(UUID userId, RoleCode role, UUID unitId) {
        this.userId = userId;
        this.role = role;
        this.unitId = unitId;
    }

    public UUID getUserId() {
        return userId;
    }

    public RoleCode getRole() {
        return role;
    }

    public UUID getUnitId() {
        return unitId;
    }
}
