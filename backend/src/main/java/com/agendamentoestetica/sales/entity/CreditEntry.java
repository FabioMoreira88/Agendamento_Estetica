package com.agendamentoestetica.sales.entity;

import com.agendamentoestetica.sales.enums.CreditEntryType;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

/** Entrada ou saída do crédito de um cliente. O banco recusa alterações. */
@Entity
@Immutable
public class CreditEntry {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID clientId;

    @Column(nullable = false)
    private UUID unitId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private CreditEntryType type;

    /** Negativo quando o crédito sai. */
    @Column(nullable = false)
    private BigDecimal amount;

    private UUID depositId;

    private UUID paymentId;

    private UUID requestId;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar")
    private PaymentMethod method;

    private String reason;

    @Column(nullable = false)
    private Instant occurredAt;

    @Column(nullable = false)
    private UUID actorId;

    protected CreditEntry() {}

    private CreditEntry(UUID clientId, UUID unitId, CreditEntryType type, BigDecimal amount, String reason, UUID actorId) {
        this.clientId = clientId;
        this.unitId = unitId;
        this.type = type;
        this.amount = amount;
        this.reason = reason;
        this.actorId = actorId;
        occurredAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public static CreditEntry fromDeposit(Deposit deposit, BigDecimal amount, String reason, UUID actorId) {
        CreditEntry entry = new CreditEntry(
                deposit.getClientId(), deposit.getUnitId(), CreditEntryType.DEPOSIT, amount, reason, actorId);
        entry.depositId = deposit.getId();
        return entry;
    }

    public static CreditEntry spentOn(Sale sale, Payment payment) {
        CreditEntry entry = new CreditEntry(
                sale.getClientId(),
                sale.getUnitId(),
                CreditEntryType.SALE_PAYMENT,
                payment.getAmount().negate(),
                null,
                payment.getReceivedBy());
        entry.paymentId = payment.getId();
        return entry;
    }

    public static CreditEntry returnedFrom(Sale sale, Payment payment, BigDecimal amount, String reason, UUID actorId) {
        CreditEntry entry =
                new CreditEntry(sale.getClientId(), sale.getUnitId(), CreditEntryType.SALE_REFUND, amount, reason, actorId);
        entry.paymentId = payment.getId();
        return entry;
    }

    public static CreditEntry payout(
            UUID clientId,
            UUID unitId,
            UUID requestId,
            PaymentMethod method,
            BigDecimal amount,
            String reason,
            UUID actorId) {
        CreditEntry entry = new CreditEntry(clientId, unitId, CreditEntryType.PAYOUT, amount.negate(), reason, actorId);
        entry.requestId = requestId;
        entry.method = method;
        return entry;
    }

    public UUID getId() {
        return id;
    }

    public UUID getClientId() {
        return clientId;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public CreditEntryType getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public String getReason() {
        return reason;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public UUID getActorId() {
        return actorId;
    }
}
