package com.agendamentoestetica.finance.internal;


import com.agendamentoestetica.shared.ApiException;
import com.agendamentoestetica.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** Caixa de uma unidade, da abertura ao fechamento. O banco recusa mudar o que já foi registrado. */
@Entity
class CashSession extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private BigDecimal openingAmount;

    @Column(nullable = false, updatable = false)
    private Instant openedAt;

    @Column(nullable = false, updatable = false)
    private UUID openedBy;

    private BigDecimal countedAmount;

    private BigDecimal expectedAmount;

    private Instant closedAt;

    private UUID closedBy;

    private String differenceReason;

    private UUID justifiedBy;

    protected CashSession() {}

    CashSession(UUID unitId, BigDecimal openingAmount, UUID openedBy) {
        this.unitId = unitId;
        this.openingAmount = openingAmount;
        this.openedBy = openedBy;
        openedAt = now();
    }

    void close(BigDecimal counted, BigDecimal expected, UUID actorId) {
        requireOpen();
        countedAmount = counted;
        expectedAmount = expected;
        closedBy = actorId;
        closedAt = now();
    }

    void justify(String reason, UUID actorId) {
        if (!needsJustification()) {
            throw ApiException.conflict("Este caixa não tem diferença para justificar.");
        }
        differenceReason = reason;
        justifiedBy = actorId;
    }

    void requireOpen() {
        if (!isOpen()) {
            throw ApiException.conflict("Este caixa já foi fechado.");
        }
    }

    boolean isOpen() {
        return closedAt == null;
    }

    /** Positiva quando sobrou dinheiro, negativa quando faltou e nula com o caixa aberto. */
    BigDecimal getDifference() {
        return isOpen() ? null : countedAmount.subtract(expectedAmount);
    }

    boolean needsJustification() {
        return !isOpen() && getDifference().signum() != 0 && differenceReason == null;
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    UUID getUnitId() {
        return unitId;
    }

    BigDecimal getOpeningAmount() {
        return openingAmount;
    }

    Instant getOpenedAt() {
        return openedAt;
    }

    UUID getOpenedBy() {
        return openedBy;
    }

    BigDecimal getCountedAmount() {
        return countedAmount;
    }

    BigDecimal getExpectedAmount() {
        return expectedAmount;
    }

    Instant getClosedAt() {
        return closedAt;
    }

    UUID getClosedBy() {
        return closedBy;
    }

    String getDifferenceReason() {
        return differenceReason;
    }

    UUID getJustifiedBy() {
        return justifiedBy;
    }
}
