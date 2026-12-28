package com.agendamentoestetica.finance.entity;

import com.agendamentoestetica.shared.entity.BaseEntity;
import com.agendamentoestetica.shared.exception.ApiException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** Caixa de uma unidade, da abertura ao fechamento. O banco recusa mudar o que já foi registrado. */
@Entity
public class CashSession extends BaseEntity {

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

    public CashSession(UUID unitId, BigDecimal openingAmount, UUID openedBy) {
        this.unitId = unitId;
        this.openingAmount = openingAmount;
        this.openedBy = openedBy;
        openedAt = now();
    }

    public void close(BigDecimal counted, BigDecimal expected, UUID actorId) {
        requireOpen();
        countedAmount = counted;
        expectedAmount = expected;
        closedBy = actorId;
        closedAt = now();
    }

    public void justify(String reason, UUID actorId) {
        if (!needsJustification()) {
            throw ApiException.conflict("Este caixa não tem diferença para justificar.");
        }
        differenceReason = reason;
        justifiedBy = actorId;
    }

    public void requireOpen() {
        if (!isOpen()) {
            throw ApiException.conflict("Este caixa já foi fechado.");
        }
    }

    public boolean isOpen() {
        return closedAt == null;
    }

    /** Positiva quando sobrou dinheiro, negativa quando faltou e nula com o caixa aberto. */
    public BigDecimal getDifference() {
        return isOpen() ? null : countedAmount.subtract(expectedAmount);
    }

    public boolean needsJustification() {
        return !isOpen() && getDifference().signum() != 0 && differenceReason == null;
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public UUID getUnitId() {
        return unitId;
    }

    public BigDecimal getOpeningAmount() {
        return openingAmount;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public UUID getOpenedBy() {
        return openedBy;
    }

    public BigDecimal getCountedAmount() {
        return countedAmount;
    }

    public BigDecimal getExpectedAmount() {
        return expectedAmount;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public UUID getClosedBy() {
        return closedBy;
    }

    public String getDifferenceReason() {
        return differenceReason;
    }

    public UUID getJustifiedBy() {
        return justifiedBy;
    }
}
