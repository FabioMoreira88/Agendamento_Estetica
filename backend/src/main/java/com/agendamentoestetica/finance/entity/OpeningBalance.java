package com.agendamentoestetica.finance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Quanto a unidade tinha no começo de um dia. A partir dele, o fluxo de caixa calcula o saldo dos outros dias. */
@Entity
public class OpeningBalance {

    @Id
    private UUID unitId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate asOf;

    protected OpeningBalance() {}

    public OpeningBalance(UUID unitId) {
        this.unitId = unitId;
    }

    public void change(BigDecimal amount, LocalDate asOf) {
        this.amount = amount;
        this.asOf = asOf;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getAsOf() {
        return asOf;
    }
}
