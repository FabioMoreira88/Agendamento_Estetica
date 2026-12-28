package com.agendamentoestetica.commission.entity;

import com.agendamentoestetica.catalog.enums.CommissionType;
import com.agendamentoestetica.commission.dto.AppliedRule;
import com.agendamentoestetica.commission.enums.CommissionSource;
import com.agendamentoestetica.commission.enums.CommissionStatus;
import com.agendamentoestetica.packages.ChargedSession;
import com.agendamentoestetica.professional.enums.ProfessionalBond;
import com.agendamentoestetica.sales.ChargedSale;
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

/**
 * Comissão de um serviço concluído. A do empregado é devida inteira na conclusão. A do parceiro é devida na proporção
 * do que o cliente pagou da conta, que pode ser a do atendimento ou a do pacote.
 */
@Entity
public class Commission {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private UUID professionalId;

    @Column(nullable = false, updatable = false)
    private UUID appointmentId;

    /** Nulo quando o serviço foi uma sessão de pacote. */
    @Column(updatable = false)
    private UUID saleItemId;

    @Column(updatable = false)
    private UUID packageSessionId;

    @Column(nullable = false, updatable = false)
    private UUID serviceId;

    @Column(nullable = false, updatable = false)
    private String description;

    @Column(nullable = false, updatable = false)
    private LocalDate performedOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, columnDefinition = "varchar")
    private ProfessionalBond bond;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar")
    private CommissionSource source;

    private String campaignName;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar")
    private CommissionType type;

    private BigDecimal value;

    @Column(nullable = false)
    private BigDecimal base;

    @Column(nullable = false)
    private BigDecimal saleTotal;

    @Column(nullable = false)
    private BigDecimal salePaid;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private BigDecimal due;

    @Column(nullable = false)
    private BigDecimal paidOut = BigDecimal.ZERO.setScale(2);

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Commission() {}

    /** @param rule nula quando nenhuma se aplica */
    public Commission(
            ChargedSale sale,
            ChargedSale.ChargedService service,
            LocalDate performedOn,
            ProfessionalBond bond,
            AppliedRule rule) {
        unitId = sale.unitId();
        appointmentId = sale.appointmentId();
        professionalId = service.professionalId();
        saleItemId = service.itemId();
        serviceId = service.serviceId();
        description = service.description();
        this.performedOn = performedOn;
        this.bond = bond;
        base = service.price();
        saleTotal = sale.total();
        salePaid = sale.paid();
        createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        copy(rule);
        calculate();
    }

    /** @param rule nula quando nenhuma se aplica */
    public Commission(ChargedSession session, LocalDate performedOn, ProfessionalBond bond, AppliedRule rule) {
        unitId = session.unitId();
        appointmentId = session.appointmentId();
        professionalId = session.professionalId();
        packageSessionId = session.id();
        serviceId = session.serviceId();
        description = session.description();
        this.performedOn = performedOn;
        this.bond = bond;
        base = session.value();
        saleTotal = session.packageTotal();
        salePaid = session.packagePaid();
        createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        copy(rule);
        calculate();
    }

    /** Só para quem ainda não tinha regra. A que já foi aplicada não muda. */
    public void applyRule(AppliedRule rule) {
        if (source != null) {
            throw new IllegalStateException("A comissão já tem uma regra");
        }
        copy(rule);
        calculate();
    }

    public void updateSale(BigDecimal price, BigDecimal total, BigDecimal paid) {
        base = price;
        saleTotal = total;
        salePaid = paid;
        calculate();
    }

    /** @param payment negativo quando desconta o que o cliente recebeu de volta */
    public void pay(BigDecimal payment) {
        paidOut = paidOut.add(payment);
    }

    public void undoPayment(BigDecimal payment) {
        paidOut = paidOut.subtract(payment);
        calculate();
    }

    private void copy(AppliedRule rule) {
        if (rule != null) {
            source = rule.source();
            campaignName = rule.campaignName();
            type = rule.type();
            value = rule.value();
        }
    }

    private void calculate() {
        BigDecimal calculated = BigDecimal.ZERO.setScale(2);
        if (type != null) {
            calculated = type == CommissionType.FIXED
                    ? value
                    : base.multiply(value).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
        }
        if (bond == ProfessionalBond.EMPLOYEE) {
            // O que o empregado já recebeu não volta, nem quando um desconto é dado depois.
            amount = calculated.max(paidOut);
            due = amount;
        } else {
            amount = calculated;
            due = salePaid.compareTo(saleTotal) >= 0
                    ? amount
                    : amount.multiply(salePaid).divide(saleTotal, 2, RoundingMode.HALF_UP);
        }
    }

    /** O que entra no próximo pagamento. Negativo quando será descontado. */
    public BigDecimal getPayable() {
        return due.subtract(paidOut);
    }

    /** O que ainda depende de o cliente pagar. */
    public BigDecimal getWaiting() {
        return amount.subtract(due);
    }

    public CommissionStatus getStatus() {
        if (source == null) {
            return CommissionStatus.NO_RULE;
        }
        if (getPayable().signum() != 0) {
            return CommissionStatus.PAYABLE;
        }
        return getWaiting().signum() == 0 ? CommissionStatus.SETTLED : CommissionStatus.WAITING_CLIENT;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public UUID getProfessionalId() {
        return professionalId;
    }

    public UUID getAppointmentId() {
        return appointmentId;
    }

    public UUID getSaleItemId() {
        return saleItemId;
    }

    public UUID getPackageSessionId() {
        return packageSessionId;
    }

    public UUID getServiceId() {
        return serviceId;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getPerformedOn() {
        return performedOn;
    }

    public ProfessionalBond getBond() {
        return bond;
    }

    public CommissionSource getSource() {
        return source;
    }

    public String getCampaignName() {
        return campaignName;
    }

    public CommissionType getType() {
        return type;
    }

    public BigDecimal getValue() {
        return value;
    }

    public BigDecimal getBase() {
        return base;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getPaidOut() {
        return paidOut;
    }
}
