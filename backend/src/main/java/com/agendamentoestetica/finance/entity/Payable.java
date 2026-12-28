package com.agendamentoestetica.finance.entity;

import com.agendamentoestetica.finance.enums.PayableStatus;
import com.agendamentoestetica.shared.entity.BaseEntity;
import com.agendamentoestetica.shared.exception.ApiException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

/** Conta a pagar de uma unidade. Paga ou cancelada, não muda mais, e um pagamento desfeito a reabre. */
@Entity
public class Payable extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false)
    private UUID categoryId;

    private UUID supplierId;

    @Column(nullable = false)
    private String description;

    private String notes;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate dueOn;

    @Column(nullable = false)
    private LocalDate referenceMonth;

    @Column(updatable = false)
    private UUID seriesId;

    @Column(updatable = false)
    private int seriesPosition;

    @Column(updatable = false)
    private int seriesSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private PayableStatus status = PayableStatus.OPEN;

    private String cancellationReason;

    @OneToMany(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "payable_id", nullable = false, updatable = false)
    @OrderBy("createdAt, id")
    @BatchSize(size = 100)
    private List<PayablePayment> payments = new ArrayList<>();

    protected Payable() {}

    /** @param seriesId nulo quando a conta não se repete */
    public Payable(UUID unitId, UUID seriesId, int seriesPosition, int seriesSize) {
        this.unitId = unitId;
        this.seriesId = seriesId;
        this.seriesPosition = seriesPosition;
        this.seriesSize = seriesSize;
    }

    public void update(
            UUID categoryId,
            UUID supplierId,
            String description,
            String notes,
            BigDecimal amount,
            LocalDate dueOn,
            YearMonth referenceMonth) {
        requireOpen();
        this.categoryId = categoryId;
        this.supplierId = supplierId;
        this.description = description;
        this.notes = notes;
        this.amount = amount;
        this.dueOn = dueOn;
        this.referenceMonth = referenceMonth.atDay(1);
    }

    public void pay(PayablePayment payment) {
        requireOpen();
        payments.add(payment);
        status = PayableStatus.PAID;
    }

    public PayablePayment reversePayment(String reason, UUID actorId) {
        PayablePayment current = getCurrentPayment()
                .orElseThrow(() -> ApiException.conflict("Esta conta não está paga. Atualize a página."));
        current.reverse(reason, actorId);
        status = PayableStatus.OPEN;
        return current;
    }

    public void cancel(String reason) {
        requireOpen();
        cancellationReason = reason;
        status = PayableStatus.CANCELLED;
    }

    private void requireOpen() {
        if (status == PayableStatus.PAID) {
            throw ApiException.conflict("Esta conta já foi paga. Desfaça o pagamento antes.");
        }
        if (status == PayableStatus.CANCELLED) {
            throw ApiException.conflict("Esta conta foi cancelada.");
        }
    }

    public Optional<PayablePayment> getCurrentPayment() {
        return payments.stream().filter(payment -> !payment.isReversed()).findFirst();
    }

    public List<PayablePayment> getPayments() {
        return List.copyOf(payments);
    }

    public UUID getUnitId() {
        return unitId;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public UUID getSupplierId() {
        return supplierId;
    }

    public String getDescription() {
        return description;
    }

    public String getNotes() {
        return notes;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getDueOn() {
        return dueOn;
    }

    public YearMonth getReferenceMonth() {
        return YearMonth.from(referenceMonth);
    }

    public UUID getSeriesId() {
        return seriesId;
    }

    public int getSeriesPosition() {
        return seriesPosition;
    }

    public int getSeriesSize() {
        return seriesSize;
    }

    public PayableStatus getStatus() {
        return status;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }
}
