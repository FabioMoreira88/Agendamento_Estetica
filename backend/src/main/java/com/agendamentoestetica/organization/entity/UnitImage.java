package com.agendamentoestetica.organization.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Imagem PNG de uma unidade, ou da empresa quando {@code unitId} é nulo. Nunca muda: uma troca cria outra. */
@Entity
public class UnitImage {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private byte[] content;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected UnitImage() {}

    public UnitImage(UUID unitId, byte[] content) {
        this.unitId = unitId;
        this.content = content;
        createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public byte[] getContent() {
        return content;
    }
}
