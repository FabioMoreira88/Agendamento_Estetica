package com.agendamentoestetica.finance.internal;


import com.agendamentoestetica.sales.MoneyMoved;
import com.agendamentoestetica.sales.PaymentMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Parcela que a operadora deve depositar. Negativa quando é um estorno que ela ainda vai descontar. */
@Entity
class CardReceivable {

    enum Status {
        PENDING,
        SETTLED,
        /** Estornada por inteiro antes de cair. */
        CANCELLED
    }

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, columnDefinition = "varchar")
    private MovementType type;

    @Column(nullable = false, updatable = false)
    private UUID sourceId;

    @Column(nullable = false, updatable = false)
    private UUID subjectId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, columnDefinition = "varchar")
    private PaymentMethod method;

    @Column(nullable = false, updatable = false)
    private int installment;

    @Column(nullable = false, updatable = false)
    private int installments;

    @Column(updatable = false)
    private String authorizationCode;

    @Column(nullable = false, updatable = false)
    private Instant soldAt;

    @Column(nullable = false, updatable = false)
    private BigDecimal gross;

    @Column(nullable = false)
    private BigDecimal refunded;

    @Column(updatable = false)
    private BigDecimal feePercent;

    @Column(nullable = false)
    private BigDecimal fee;

    @Column(nullable = false, updatable = false)
    private LocalDate dueOn;

    private UUID settlementId;

    protected CardReceivable() {}

    /** @param feePercent nulo quando a taxa não está cadastrada */
    CardReceivable(MoneyMoved moved, int installment, BigDecimal gross, BigDecimal feePercent, LocalDate dueOn) {
        unitId = moved.unitId();
        type = MovementType.of(moved.cause());
        sourceId = moved.sourceId();
        subjectId = moved.subjectId();
        method = moved.method();
        installments = moved.installments();
        authorizationCode = moved.authorizationCode();
        soldAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.installment = installment;
        this.gross = gross;
        this.feePercent = feePercent;
        this.dueOn = dueOn;
        refunded = BigDecimal.ZERO;
        calculateFee();
    }

    void refund(BigDecimal amount) {
        refunded = refunded.add(amount);
        calculateFee();
    }

    private void calculateFee() {
        fee = feePercent == null
                ? BigDecimal.ZERO
                : getRemaining().multiply(feePercent).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
    }

    void settle(UUID settlementId) {
        this.settlementId = settlementId;
    }

    void release() {
        settlementId = null;
    }

    Status getStatus() {
        if (settlementId != null) {
            return Status.SETTLED;
        }
        return getRemaining().signum() == 0 ? Status.CANCELLED : Status.PENDING;
    }

    /** Valor da parcela sem o que foi estornado, antes da taxa. */
    BigDecimal getRemaining() {
        return gross.subtract(refunded);
    }

    /** O que deve cair na conta. */
    BigDecimal getNet() {
        return getRemaining().subtract(fee);
    }

    UUID getId() {
        return id;
    }

    UUID getUnitId() {
        return unitId;
    }

    MovementType getType() {
        return type;
    }

    UUID getSubjectId() {
        return subjectId;
    }

    PaymentMethod getMethod() {
        return method;
    }

    int getInstallment() {
        return installment;
    }

    int getInstallments() {
        return installments;
    }

    String getAuthorizationCode() {
        return authorizationCode;
    }

    Instant getSoldAt() {
        return soldAt;
    }

    BigDecimal getRefunded() {
        return refunded;
    }

    BigDecimal getFeePercent() {
        return feePercent;
    }

    BigDecimal getFee() {
        return fee;
    }

    LocalDate getDueOn() {
        return dueOn;
    }
}
