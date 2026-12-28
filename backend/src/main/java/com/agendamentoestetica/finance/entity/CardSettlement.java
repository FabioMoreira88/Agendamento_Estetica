package com.agendamentoestetica.finance.entity;

import com.agendamentoestetica.shared.exception.ApiException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Depósito da operadora conferido com o extrato. */
@Entity
public class CardSettlement {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private LocalDate receivedOn;

    @Column(nullable = false, updatable = false)
    private int items;

    @Column(nullable = false, updatable = false)
    private BigDecimal expectedAmount;

    @Column(nullable = false, updatable = false)
    private BigDecimal receivedAmount;

    @Column(updatable = false)
    private String differenceReason;

    @Column(nullable = false, updatable = false)
    private Instant settledAt;

    @Column(nullable = false, updatable = false)
    private UUID settledBy;

    private Instant reversedAt;

    private UUID reversedBy;

    private String reversalReason;

    protected CardSettlement() {}

    public CardSettlement(
            UUID unitId,
            LocalDate receivedOn,
            int items,
            BigDecimal expectedAmount,
            BigDecimal receivedAmount,
            String differenceReason,
            UUID settledBy) {
        this.unitId = unitId;
        this.receivedOn = receivedOn;
        this.items = items;
        this.expectedAmount = expectedAmount;
        this.receivedAmount = receivedAmount;
        this.differenceReason = differenceReason;
        this.settledBy = settledBy;
        settledAt = now();
    }

    public void reverse(String reason, UUID actorId) {
        if (reversedAt != null) {
            throw ApiException.conflict("Esta conferência já foi desfeita.");
        }
        reversalReason = reason;
        reversedBy = actorId;
        reversedAt = now();
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public LocalDate getReceivedOn() {
        return receivedOn;
    }

    public int getItems() {
        return items;
    }

    public BigDecimal getExpectedAmount() {
        return expectedAmount;
    }

    public BigDecimal getReceivedAmount() {
        return receivedAmount;
    }

    /** Positiva quando caiu mais do que o esperado. */
    public BigDecimal getDifference() {
        return receivedAmount.subtract(expectedAmount);
    }

    public String getDifferenceReason() {
        return differenceReason;
    }

    public Instant getSettledAt() {
        return settledAt;
    }

    public UUID getSettledBy() {
        return settledBy;
    }

    public Instant getReversedAt() {
        return reversedAt;
    }

    public UUID getReversedBy() {
        return reversedBy;
    }

    public String getReversalReason() {
        return reversalReason;
    }
}
