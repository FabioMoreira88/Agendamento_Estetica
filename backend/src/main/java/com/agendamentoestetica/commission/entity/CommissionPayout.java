package com.agendamentoestetica.commission.entity;

import com.agendamentoestetica.shared.exception.ApiException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.UuidGenerator;

/** Pagamento das comissões de um profissional em uma unidade. */
@Entity
public class CommissionPayout {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private UUID professionalId;

    @Column(nullable = false, updatable = false)
    private LocalDate until;

    @Column(nullable = false, updatable = false)
    private LocalDate paidOn;

    @Column(nullable = false, updatable = false)
    private BigDecimal amount;

    @Column(updatable = false)
    private String note;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false, updatable = false)
    private UUID createdBy;

    private Instant reversedAt;

    private UUID reversedBy;

    private String reversalReason;

    @ElementCollection
    @CollectionTable(name = "commission_payout_item", joinColumns = @JoinColumn(name = "payout_id"))
    @BatchSize(size = 100)
    private Set<PayoutItem> items = new HashSet<>();

    protected CommissionPayout() {}

    public CommissionPayout(
            UUID unitId,
            UUID professionalId,
            LocalDate until,
            LocalDate paidOn,
            Set<PayoutItem> items,
            String note,
            UUID createdBy) {
        this.unitId = unitId;
        this.professionalId = professionalId;
        this.until = until;
        this.paidOn = paidOn;
        this.items.addAll(items);
        this.note = note;
        this.createdBy = createdBy;
        amount = items.stream().map(PayoutItem::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        createdAt = now();
    }

    public void reverse(String reason, UUID actorId) {
        if (reversedAt != null) {
            throw ApiException.conflict("Este pagamento já foi desfeito.");
        }
        reversalReason = reason;
        reversedBy = actorId;
        reversedAt = now();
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

    public UUID getProfessionalId() {
        return professionalId;
    }

    public LocalDate getUntil() {
        return until;
    }

    public LocalDate getPaidOn() {
        return paidOn;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getNote() {
        return note;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getReversedAt() {
        return reversedAt;
    }

    public UUID getReversedBy() {
        return reversedBy;
    }

    public String getReversalReason() {
        return reversalReason;
    }

    public Set<PayoutItem> getItems() {
        return Set.copyOf(items);
    }
}
