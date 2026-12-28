package com.agendamentoestetica.finance.entity;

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
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

/** Dinheiro que entrou ou saiu de uma unidade. O banco recusa alterações. */
@Entity
@Immutable
public class MoneyMovement {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID unitId;

    private UUID sessionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private MovementType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private PaymentMethod method;

    /** Negativo quando sai. */
    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private UUID sourceId;

    private UUID subjectId;

    private String reason;

    @Column(nullable = false)
    private Instant occurredAt;

    @Column(nullable = false)
    private UUID actorId;

    protected MoneyMovement() {}

    private MoneyMovement(
            UUID unitId,
            UUID sessionId,
            MovementType type,
            PaymentMethod method,
            BigDecimal amount,
            UUID sourceId,
            UUID actorId) {
        this.unitId = unitId;
        this.sessionId = sessionId;
        this.type = type;
        this.method = method;
        this.amount = amount;
        this.sourceId = sourceId;
        this.actorId = actorId;
        occurredAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    /** @param sessionId nulo quando não há caixa aberto, o que só o dinheiro exige */
    public static MoneyMovement from(MoneyMoved moved, UUID sessionId, UUID actorId) {
        MoneyMovement movement = new MoneyMovement(
                moved.unitId(),
                sessionId,
                MovementType.of(moved.cause()),
                moved.method(),
                moved.amount(),
                moved.sourceId(),
                actorId);
        movement.subjectId = moved.subjectId();
        return movement;
    }

    /** Sangria ou suprimento. */
    public static MoneyMovement manual(
            CashSession session, MovementType type, BigDecimal amount, UUID requestId, String reason, UUID actorId) {
        MoneyMovement movement = new MoneyMovement(
                session.getUnitId(), session.getId(), type, PaymentMethod.CASH, amount, requestId, actorId);
        movement.reason = reason;
        return movement;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public MovementType getType() {
        return type;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public UUID getSubjectId() {
        return subjectId;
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
