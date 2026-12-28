package com.agendamentoestetica.sales.entity;

import com.agendamentoestetica.sales.enums.DepositStatus;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Sinal pago antes do atendimento. Depois de recebido, só a situação muda. */
@Entity
public class Deposit {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private UUID clientId;

    @Column(nullable = false, updatable = false)
    private UUID appointmentId;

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

    @Column(updatable = false)
    private int noticeHours;

    @Column(nullable = false, updatable = false)
    private Instant receivedAt;

    @Column(nullable = false, updatable = false)
    private UUID receivedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private DepositStatus status = DepositStatus.HELD;

    private Instant settledAt;

    private UUID settledBy;

    private String settleReason;

    protected Deposit() {}

    public Deposit(
            UUID unitId,
            UUID clientId,
            UUID appointmentId,
            UUID requestId,
            PaymentMethod method,
            BigDecimal amount,
            int installments,
            String authorizationCode,
            int noticeHours,
            UUID receivedBy) {
        this.unitId = unitId;
        this.clientId = clientId;
        this.appointmentId = appointmentId;
        this.requestId = requestId;
        this.method = method;
        this.amount = amount;
        this.installments = installments;
        this.authorizationCode = authorizationCode;
        this.noticeHours = noticeHours;
        this.receivedBy = receivedBy;
        receivedAt = now();
    }

    public void settle(DepositStatus status, UUID actorId, String reason) {
        this.status = status;
        settledAt = now();
        settledBy = actorId;
        settleReason = reason;
    }

    /** Até quando o cliente pode cancelar sem perder o sinal. */
    public Instant getCancellableUntil(Instant startsAt) {
        return startsAt.minus(Duration.ofHours(noticeHours));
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

    public UUID getClientId() {
        return clientId;
    }

    public UUID getAppointmentId() {
        return appointmentId;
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

    public DepositStatus getStatus() {
        return status;
    }

    public String getSettleReason() {
        return settleReason;
    }
}
