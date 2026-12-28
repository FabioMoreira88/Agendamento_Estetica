package com.agendamentoestetica.stock.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

/** O que mudou no saldo de um produto. Nunca muda depois de gravada. */
@Entity
@Immutable
public class StockMovement {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private StockOperation operation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private StockBalance balance;

    @Column(nullable = false)
    private int number;

    @ManyToOne(fetch = FetchType.LAZY)
    private StockLot lot;

    private UUID serviceId;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Column(nullable = false)
    private BigDecimal lotQuantity;

    @Column(nullable = false)
    private BigDecimal cost;

    @Column(nullable = false)
    private BigDecimal balanceAfter;

    @Column(nullable = false)
    private BigDecimal averageAfter;

    protected StockMovement() {}

    StockMovement(
            StockOperation operation,
            StockBalance balance,
            StockLot lot,
            UUID serviceId,
            BigDecimal quantity,
            BigDecimal lotQuantity,
            BigDecimal cost) {
        this.operation = operation;
        this.balance = balance;
        this.lot = lot;
        this.serviceId = serviceId;
        this.quantity = quantity;
        this.lotQuantity = lotQuantity;
        this.cost = cost;
        number = balance.getMovements();
        balanceAfter = balance.getQuantity();
        averageAfter = balance.getAverageCost();
    }

    public UUID getId() {
        return id;
    }

    public StockOperation getOperation() {
        return operation;
    }

    public StockBalance getBalance() {
        return balance;
    }

    public int getNumber() {
        return number;
    }

    public StockLot getLot() {
        return lot;
    }

    public UUID getServiceId() {
        return serviceId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getLotQuantity() {
        return lotQuantity;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public BigDecimal getAverageAfter() {
        return averageAfter;
    }
}
