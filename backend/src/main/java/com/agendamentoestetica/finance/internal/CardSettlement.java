package com.agendamentoestetica.finance.internal;


import com.agendamentoestetica.shared.ApiException;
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
class CardSettlement {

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

    CardSettlement(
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

    void reverse(String reason, UUID actorId) {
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

    UUID getId() {
        return id;
    }

    UUID getUnitId() {
        return unitId;
    }

    LocalDate getReceivedOn() {
        return receivedOn;
    }

    int getItems() {
        return items;
    }

    BigDecimal getExpectedAmount() {
        return expectedAmount;
    }

    BigDecimal getReceivedAmount() {
        return receivedAmount;
    }

    /** Positiva quando caiu mais do que o esperado. */
    BigDecimal getDifference() {
        return receivedAmount.subtract(expectedAmount);
    }

    String getDifferenceReason() {
        return differenceReason;
    }

    Instant getSettledAt() {
        return settledAt;
    }

    UUID getSettledBy() {
        return settledBy;
    }

    Instant getReversedAt() {
        return reversedAt;
    }

    UUID getReversedBy() {
        return reversedBy;
    }

    String getReversalReason() {
        return reversalReason;
    }
}
