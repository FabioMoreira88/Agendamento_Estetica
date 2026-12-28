package com.agendamentoestetica.sales.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

/** Devolução de um pagamento, inteira ou em parte. O banco recusa alterações. */
@Entity
@Immutable
public class Refund {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID requestId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private String reason;

    @Column(nullable = false)
    private Instant refundedAt;

    @Column(nullable = false)
    private UUID refundedBy;

    /** Se virou crédito do cliente, em vez de voltar pela forma do pagamento. */
    @Column(nullable = false)
    private boolean credited;

    protected Refund() {}

    public Refund(UUID requestId, BigDecimal amount, String reason, UUID refundedBy, boolean credited) {
        this.requestId = requestId;
        this.amount = amount;
        this.reason = reason;
        this.refundedBy = refundedBy;
        this.credited = credited;
        refundedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public UUID getId() {
        return id;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public boolean isCredited() {
        return credited;
    }

    public String getReason() {
        return reason;
    }

    public Instant getRefundedAt() {
        return refundedAt;
    }

    public UUID getRefundedBy() {
        return refundedBy;
    }
}
