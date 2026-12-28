package com.agendamentoestetica.finance.entity;

import com.agendamentoestetica.finance.enums.PayableMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Pagamento de uma conta a pagar. O banco só aceita que seja desfeito, uma vez. */
@Entity
public class PayablePayment {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, columnDefinition = "varchar")
    private PayableMethod method;

    @Column(nullable = false, updatable = false)
    private BigDecimal amount;

    @Column(nullable = false, updatable = false)
    private LocalDate paidOn;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false, updatable = false)
    private UUID createdBy;

    private Instant reversedAt;

    private UUID reversedBy;

    private String reversalReason;

    protected PayablePayment() {}

    public PayablePayment(PayableMethod method, BigDecimal amount, LocalDate paidOn, UUID createdBy) {
        this.method = method;
        this.amount = amount;
        this.paidOn = paidOn;
        this.createdBy = createdBy;
        createdAt = now();
    }

    public void reverse(String reason, UUID actorId) {
        reversalReason = reason;
        reversedBy = actorId;
        reversedAt = now();
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public boolean isReversed() {
        return reversedAt != null;
    }

    public UUID getId() {
        return id;
    }

    public PayableMethod getMethod() {
        return method;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getPaidOn() {
        return paidOn;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public UUID getCreatedBy() {
        return createdBy;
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
