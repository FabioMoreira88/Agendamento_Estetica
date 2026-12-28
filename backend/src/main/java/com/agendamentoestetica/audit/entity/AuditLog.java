package com.agendamentoestetica.audit.entity;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.dto.AuditLogResponse;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
public class AuditLog {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private Instant occurredAt;

    private UUID actorId;

    private UUID unitId;

    @Column(nullable = false)
    private String action;

    @Column(nullable = false)
    private String entityType;

    private UUID entityId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, AuditEntry.Change> changes;

    protected AuditLog() {}

    public AuditLog(Instant occurredAt, UUID actorId, AuditEntry entry) {
        this.occurredAt = occurredAt;
        this.actorId = actorId;
        this.unitId = entry.unitId();
        this.action = entry.action();
        this.entityType = entry.entityType();
        this.entityId = entry.entityId();
        this.changes = entry.changes();
    }

    public UUID getActorId() {
        return actorId;
    }

    public String getEntityType() {
        return entityType;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public AuditLogResponse toResponse(String actorName, String entityName) {
        return new AuditLogResponse(
                id, occurredAt, actorId, actorName, unitId, action, entityType, entityId, entityName, changes);
    }
}
