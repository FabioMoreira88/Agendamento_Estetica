package com.agendamentoestetica.finance.entity;

import com.agendamentoestetica.finance.enums.CardReceivableStatus;
import com.agendamentoestetica.finance.enums.MovementType;
import com.agendamentoestetica.sales.MoneyMoved;
import com.agendamentoestetica.sales.enums.PaymentMethod;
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
public class CardReceivable {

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
    public CardReceivable(MoneyMoved moved, int installment, BigDecimal gross, BigDecimal feePercent, LocalDate dueOn) {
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

    public void refund(BigDecimal amount) {
        refunded = refunded.add(amount);
        calculateFee();
    }

    private void calculateFee() {
        fee = feePercent == null
                ? BigDecimal.ZERO
                : gross.subtract(refunded).multiply(feePercent).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
    }

    public void settle(UUID settlementId) {
        this.settlementId = settlementId;
    }

    public void release() {
        settlementId = null;
    }

    public CardReceivableStatus getStatus() {
        if (settlementId != null) {
            return CardReceivableStatus.SETTLED;
        }
        return getRemaining().signum() == 0 ? CardReceivableStatus.CANCELLED : CardReceivableStatus.PENDING;
    }

    /** Valor da parcela sem o que foi estornado, antes da taxa. */
    public BigDecimal getRemaining() {
        return gross.subtract(refunded);
    }

    /** O que deve cair na conta. */
    public BigDecimal getNet() {
        return getRemaining().subtract(fee);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public MovementType getType() {
        return type;
    }

    public UUID getSubjectId() {
        return subjectId;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public int getInstallment() {
        return installment;
    }

    public int getInstallments() {
        return installments;
    }

    public String getAuthorizationCode() {
        return authorizationCode;
    }

    public Instant getSoldAt() {
        return soldAt;
    }

    public BigDecimal getRefunded() {
        return refunded;
    }

    public BigDecimal getFeePercent() {
        return feePercent;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public LocalDate getDueOn() {
        return dueOn;
    }
}
