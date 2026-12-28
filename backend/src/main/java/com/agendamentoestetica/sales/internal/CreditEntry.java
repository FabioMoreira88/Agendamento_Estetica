package com.agendamentoestetica.sales.internal;

import com.agendamentoestetica.sales.PaymentMethod;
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
class CreditEntry {

    enum Type {
        /** Sinal que não foi usado no atendimento. */
        DEPOSIT,
        /** Estorno de um pagamento feito com sinal ou crédito. */
        SALE_REFUND,
        SALE_PAYMENT,
        /** Dinheiro devolvido ao cliente. */
        PAYOUT
    }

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
    private Type type;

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

    private CreditEntry(UUID clientId, UUID unitId, Type type, BigDecimal amount, String reason, UUID actorId) {
        this.clientId = clientId;
        this.unitId = unitId;
        this.type = type;
        this.amount = amount;
        this.reason = reason;
        this.actorId = actorId;
        occurredAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    static CreditEntry fromDeposit(Deposit deposit, BigDecimal amount, String reason, UUID actorId) {
        CreditEntry entry = new CreditEntry(
                deposit.getClientId(), deposit.getUnitId(), Type.DEPOSIT, amount, reason, actorId);
        entry.depositId = deposit.getId();
        return entry;
    }

    static CreditEntry spentOn(Sale sale, Payment payment) {
        CreditEntry entry = new CreditEntry(
                sale.getClientId(),
                sale.getUnitId(),
                Type.SALE_PAYMENT,
                payment.getAmount().negate(),
                null,
                payment.getReceivedBy());
        entry.paymentId = payment.getId();
        return entry;
    }

    static CreditEntry returnedFrom(Sale sale, Payment payment, BigDecimal amount, String reason, UUID actorId) {
        CreditEntry entry =
                new CreditEntry(sale.getClientId(), sale.getUnitId(), Type.SALE_REFUND, amount, reason, actorId);
        entry.paymentId = payment.getId();
        return entry;
    }

    static CreditEntry payout(
            UUID clientId,
            UUID unitId,
            UUID requestId,
            PaymentMethod method,
            BigDecimal amount,
            String reason,
            UUID actorId) {
        CreditEntry entry = new CreditEntry(clientId, unitId, Type.PAYOUT, amount.negate(), reason, actorId);
        entry.requestId = requestId;
        entry.method = method;
        return entry;
    }

    UUID getId() {
        return id;
    }

    UUID getClientId() {
        return clientId;
    }

    UUID getUnitId() {
        return unitId;
    }

    Type getType() {
        return type;
    }

    BigDecimal getAmount() {
        return amount;
    }

    PaymentMethod getMethod() {
        return method;
    }

    String getReason() {
        return reason;
    }

    Instant getOccurredAt() {
        return occurredAt;
    }

    UUID getActorId() {
        return actorId;
    }
}
