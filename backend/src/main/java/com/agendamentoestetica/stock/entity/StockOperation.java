package com.agendamentoestetica.stock.entity;

import com.agendamentoestetica.stock.enums.StockOperationKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

/** Uma ação do estoque, com uma movimentação por produto ou lote. Nunca muda depois de gravada. */
@Entity
@Immutable
public class StockOperation {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private StockOperationKind kind;

    @Column(nullable = false)
    private UUID unitId;

    private UUID requestId;

    @Column(nullable = false)
    private LocalDate happenedOn;

    private UUID supplierId;
    private String document;
    private String reason;
    private UUID appointmentId;
    private UUID reversedId;

    @Column(nullable = false)
    private UUID createdBy;

    @Column(nullable = false)
    private Instant createdAt;

    protected StockOperation() {}

    private StockOperation(StockOperationKind kind, UUID unitId, LocalDate happenedOn, UUID createdBy) {
        this.kind = kind;
        this.unitId = unitId;
        this.happenedOn = happenedOn;
        this.createdBy = createdBy;
        createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public static StockOperation entry(
            UUID unitId, UUID requestId, LocalDate day, UUID supplierId, String document, UUID createdBy) {
        StockOperation operation = new StockOperation(StockOperationKind.ENTRY, unitId, day, createdBy);
        operation.requestId = requestId;
        operation.supplierId = supplierId;
        operation.document = document;
        return operation;
    }

    /** Saída ou contagem. */
    public static StockOperation manual(
            StockOperationKind kind, UUID unitId, UUID requestId, LocalDate day, String reason, UUID createdBy) {
        StockOperation operation = new StockOperation(kind, unitId, day, createdBy);
        operation.requestId = requestId;
        operation.reason = reason;
        return operation;
    }

    public static StockOperation consumption(UUID unitId, UUID appointmentId, LocalDate day, UUID createdBy) {
        StockOperation operation = new StockOperation(StockOperationKind.CONSUMPTION, unitId, day, createdBy);
        operation.appointmentId = appointmentId;
        return operation;
    }

    public static StockOperation reversalOf(StockOperation entry, LocalDate day, String reason, UUID createdBy) {
        StockOperation operation = new StockOperation(StockOperationKind.REVERSAL, entry.unitId, day, createdBy);
        operation.reversedId = entry.id;
        operation.supplierId = entry.supplierId;
        operation.document = entry.document;
        operation.reason = reason;
        return operation;
    }

    public UUID getId() {
        return id;
    }

    public StockOperationKind getKind() {
        return kind;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public LocalDate getHappenedOn() {
        return happenedOn;
    }

    public UUID getSupplierId() {
        return supplierId;
    }

    public String getDocument() {
        return document;
    }

    public String getReason() {
        return reason;
    }

    public UUID getAppointmentId() {
        return appointmentId;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
