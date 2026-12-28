package com.agendamentoestetica.stock.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/**
 * Saldo de um produto em uma unidade. Só muda junto com uma movimentação, e a linha é travada antes: duas mudanças ao
 * mesmo tempo esperam uma pela outra.
 */
@Entity
public class StockBalance {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(updatable = false)
    private Product product;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Column(nullable = false)
    private BigDecimal averageCost;

    @Column(nullable = false)
    private BigDecimal minimum;

    @Column(nullable = false)
    private int movements;

    protected StockBalance() {}

    /**
     * Entrada pelo valor pago. O custo médio considera só o que ainda havia: um saldo negativo não tem valor.
     *
     * @param lotChange o que passa a estar no lote
     */
    public StockMovement receive(
            StockOperation operation, StockLot lot, BigDecimal received, BigDecimal lotChange, BigDecimal cost) {
        BigDecimal held = quantity.max(BigDecimal.ZERO);
        averageCost = held.multiply(averageCost).add(cost).divide(held.add(received), 4, RoundingMode.HALF_UP);
        return move(operation, lot, null, received, lotChange, cost);
    }

    /** Saída, consumo ou diferença de contagem, pelo custo médio. */
    public StockMovement change(StockOperation operation, StockLot lot, UUID serviceId, BigDecimal change) {
        BigDecimal cost = change.abs().multiply(averageCost).setScale(2, RoundingMode.HALF_UP);
        return move(operation, lot, serviceId, change, lot == null ? BigDecimal.ZERO : change, cost);
    }

    /** @param previous a movimentação antes da entrada, ou nulo se ela foi a primeira */
    public StockMovement undo(StockOperation operation, StockMovement entry, StockMovement previous) {
        averageCost = previous == null ? BigDecimal.ZERO.setScale(4) : previous.getAverageAfter();
        return move(
                operation,
                entry.getLot(),
                null,
                entry.getQuantity().negate(),
                entry.getLotQuantity().negate(),
                entry.getCost());
    }

    private StockMovement move(
            StockOperation operation,
            StockLot lot,
            UUID serviceId,
            BigDecimal change,
            BigDecimal lotChange,
            BigDecimal cost) {
        quantity = quantity.add(change);
        movements++;
        if (lot != null) {
            lot.add(lotChange);
        }
        return new StockMovement(operation, this, lot, serviceId, change, lotChange, cost);
    }

    public void setMinimum(BigDecimal minimum) {
        this.minimum = minimum;
    }

    public BigDecimal getValue() {
        return quantity.max(BigDecimal.ZERO).multiply(averageCost).setScale(2, RoundingMode.HALF_UP);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public Product getProduct() {
        return product;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getAverageCost() {
        return averageCost;
    }

    public BigDecimal getMinimum() {
        return minimum;
    }

    public int getMovements() {
        return movements;
    }
}
