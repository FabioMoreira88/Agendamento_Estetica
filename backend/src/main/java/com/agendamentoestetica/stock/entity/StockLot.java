package com.agendamentoestetica.stock.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Parte do saldo com a mesma validade. */
@Entity
public class StockLot {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID balanceId;

    @Column(updatable = false)
    private String code;

    @Column(nullable = false, updatable = false)
    private LocalDate expiresOn;

    @Column(nullable = false)
    private BigDecimal quantity = BigDecimal.ZERO.setScale(3);

    protected StockLot() {}

    public StockLot(UUID balanceId, String code, LocalDate expiresOn) {
        this.balanceId = balanceId;
        this.code = code;
        this.expiresOn = expiresOn;
    }

    void add(BigDecimal change) {
        quantity = quantity.add(change);
    }

    public UUID getId() {
        return id;
    }

    public UUID getBalanceId() {
        return balanceId;
    }

    public String getCode() {
        return code;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }
}
