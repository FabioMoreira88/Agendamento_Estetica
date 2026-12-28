package com.agendamentoestetica.sales.entity;

import com.agendamentoestetica.sales.enums.SaleStatus;
import com.agendamentoestetica.shared.entity.BaseEntity;
import com.agendamentoestetica.shared.exception.ApiException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import org.hibernate.annotations.BatchSize;

/**
 * Conta de um atendimento ou de um pacote. Mantém o total e o valor pago sempre de acordo com os serviços e os
 * pagamentos.
 */
@Entity
public class Sale extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private UUID clientId;

    @Column(updatable = false)
    private UUID appointmentId;

    @Column(updatable = false)
    private UUID packageId;

    @Column(nullable = false)
    private BigDecimal total;

    @Column(nullable = false)
    private BigDecimal paid = BigDecimal.ZERO.setScale(2);

    @Column(nullable = false)
    private BigDecimal cancelled = BigDecimal.ZERO.setScale(2);

    private String discountReason;

    @OneToMany(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "sale_id", nullable = false, updatable = false)
    @OrderBy("position")
    @BatchSize(size = 100)
    private List<SaleItem> items = new ArrayList<>();

    @OneToMany(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "sale_id", nullable = false, updatable = false)
    @OrderBy("receivedAt, id")
    @BatchSize(size = 100)
    private List<Payment> payments = new ArrayList<>();

    protected Sale() {}

    private Sale(UUID unitId, UUID clientId, List<SaleItem> items) {
        this.unitId = unitId;
        this.clientId = clientId;
        this.items.addAll(items);
        total = sum(SaleItem::getTotal);
    }

    public static Sale ofAppointment(UUID unitId, UUID clientId, UUID appointmentId, List<SaleItem> items) {
        Sale sale = new Sale(unitId, clientId, items);
        sale.appointmentId = appointmentId;
        return sale;
    }

    public static Sale ofPackage(UUID unitId, UUID clientId, UUID packageId, List<SaleItem> items) {
        Sale sale = new Sale(unitId, clientId, items);
        sale.packageId = packageId;
        return sale;
    }

    /** @param discounts valor por item; os que faltam ficam sem desconto */
    public void changeDiscounts(Map<UUID, BigDecimal> discounts, String reason) {
        if (cancelled.signum() > 0) {
            throw ApiException.conflict("Esta conta foi encerrada com o cancelamento do pacote.");
        }
        for (SaleItem item : items) {
            BigDecimal discount = discounts.getOrDefault(item.getId(), BigDecimal.ZERO.setScale(2));
            if (discount.compareTo(item.getPrice()) > 0) {
                throw ApiException.invalid("O desconto não pode ser maior que o preço do serviço.");
            }
            item.setDiscount(discount);
        }
        total = sum(SaleItem::getTotal);
        if (total.compareTo(paid) < 0) {
            throw ApiException.conflict("O cliente já pagou mais do que isso. Estorne a diferença antes do desconto.");
        }
        discountReason = getDiscount().signum() == 0 ? null : reason;
    }

    public void receive(Payment payment) {
        if (payment.getAmount().compareTo(getBalance()) > 0) {
            throw ApiException.conflict("O valor é maior do que falta pagar nesta conta.");
        }
        payments.add(payment);
        paid = paid.add(payment.getAmount());
    }

    public void refund(Payment payment, Refund refund) {
        if (refund.getAmount().compareTo(payment.getRefundable()) > 0) {
            throw ApiException.conflict("O valor é maior do que ainda pode ser estornado deste pagamento.");
        }
        payment.add(refund);
        paid = paid.subtract(refund.getAmount());
    }

    /** Tira da conta o que não será feito. O que foi pago a mais precisa ter sido estornado antes. */
    public void cancelDownTo(BigDecimal remaining) {
        cancelled = cancelled.add(total.subtract(remaining));
        total = remaining;
    }

    public BigDecimal getBalance() {
        return total.subtract(paid);
    }

    public BigDecimal getDiscount() {
        return sum(SaleItem::getDiscount);
    }

    public SaleStatus getStatus() {
        if (getBalance().signum() == 0) {
            return SaleStatus.PAID;
        }
        return paid.signum() == 0 ? SaleStatus.DUE : SaleStatus.PARTIAL;
    }

    private BigDecimal sum(Function<SaleItem, BigDecimal> amount) {
        return items.stream().map(amount).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    public UUID getUnitId() {
        return unitId;
    }

    public UUID getClientId() {
        return clientId;
    }

    /** Nulo na conta de um pacote. */
    public UUID getAppointmentId() {
        return appointmentId;
    }

    /** Nulo na conta de um atendimento. */
    public UUID getPackageId() {
        return packageId;
    }

    public BigDecimal getCancelled() {
        return cancelled;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public BigDecimal getPaid() {
        return paid;
    }

    public String getDiscountReason() {
        return discountReason;
    }

    public List<SaleItem> getItems() {
        return List.copyOf(items);
    }

    public List<Payment> getPayments() {
        return List.copyOf(payments);
    }
}
