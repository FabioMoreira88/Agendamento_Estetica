package com.agendamentoestetica.sales.internal;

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
class Refund {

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

    protected Refund() {}

    Refund(UUID requestId, BigDecimal amount, String reason, UUID refundedBy) {
        this.requestId = requestId;
        this.amount = amount;
        this.reason = reason;
        this.refundedBy = refundedBy;
        refundedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    UUID getId() {
        return id;
    }

    UUID getRequestId() {
        return requestId;
    }

    BigDecimal getAmount() {
        return amount;
    }

    String getReason() {
        return reason;
    }

    Instant getRefundedAt() {
        return refundedAt;
    }

    UUID getRefundedBy() {
        return refundedBy;
    }
}
