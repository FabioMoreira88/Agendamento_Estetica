package com.agendamentoestetica.sales.entity;

import com.agendamentoestetica.sales.enums.PaymentMethod;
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
public class Payment {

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

    public Payment(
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

    public void add(Refund refund) {
        refunds.add(refund);
    }

    /** Quanto ainda pode ser devolvido. */
    public BigDecimal getRefundable() {
        return refunds.stream().map(Refund::getAmount).reduce(amount, BigDecimal::subtract);
    }

    public UUID getId() {
        return id;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public int getInstallments() {
        return installments;
    }

    public String getAuthorizationCode() {
        return authorizationCode;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public UUID getReceivedBy() {
        return receivedBy;
    }

    public List<Refund> getRefunds() {
        return List.copyOf(refunds);
    }
}
