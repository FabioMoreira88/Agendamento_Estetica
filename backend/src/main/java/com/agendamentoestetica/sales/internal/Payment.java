package com.agendamentoestetica.sales.internal;

import com.agendamentoestetica.sales.PaymentMethod;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.UuidGenerator;

/** Valor recebido de uma conta. O banco recusa alterações, e um erro se corrige com {@link Refund}. */
@Entity
class Payment {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID requestId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, columnDefinition = "varchar")
    private PaymentMethod method;

    @Column(nullable = false, updatable = false)
    private BigDecimal amount;

    @Column(updatable = false)
    private int installments;

    @Column(updatable = false)
    private String authorizationCode;

    @Column(nullable = false, updatable = false)
    private Instant receivedAt;

    @Column(nullable = false, updatable = false)
    private UUID receivedBy;

    @OneToMany(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "payment_id", nullable = false, updatable = false)
    @OrderBy("refundedAt, id")
    @BatchSize(size = 100)
    private List<Refund> refunds = new ArrayList<>();

    protected Payment() {}

    Payment(
            UUID requestId,
            PaymentMethod method,
            BigDecimal amount,
            int installments,
            String authorizationCode,
            UUID receivedBy) {
        this.requestId = requestId;
        this.method = method;
        this.amount = amount;
        this.installments = installments;
        this.authorizationCode = authorizationCode;
        this.receivedBy = receivedBy;
        receivedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    void add(Refund refund) {
        refunds.add(refund);
    }

    /** Quanto ainda pode ser devolvido. */
    BigDecimal getRefundable() {
        return refunds.stream().map(Refund::getAmount).reduce(amount, BigDecimal::subtract);
    }

    UUID getId() {
        return id;
    }

    UUID getRequestId() {
        return requestId;
    }

    PaymentMethod getMethod() {
        return method;
    }

    BigDecimal getAmount() {
        return amount;
    }

    int getInstallments() {
        return installments;
    }

    String getAuthorizationCode() {
        return authorizationCode;
    }

    Instant getReceivedAt() {
        return receivedAt;
    }

    UUID getReceivedBy() {
        return receivedBy;
    }

    List<Refund> getRefunds() {
        return List.copyOf(refunds);
    }
}
