package com.agendamentoestetica.stock.repository;

import com.agendamentoestetica.stock.entity.StockBalance;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface StockBalanceRepository extends JpaRepository<StockBalance, UUID> {

    @Query("select b from StockBalance b where b.unitId = :unitId and b.product.id in :productIds")
    List<StockBalance> findByProducts(UUID unitId, Collection<UUID> productIds);

    @Modifying
    @Query(
            value = """
                    INSERT INTO stock_balance (id, unit_id, product_id) VALUES (:id, :unitId, :productId)
                    ON CONFLICT DO NOTHING""",
            nativeQuery = true)
    void createIfMissing(UUID id, UUID unitId, UUID productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select b from StockBalance b
            where b.unitId = :unitId and b.product.id in :productIds order by b.product.id""")
    List<StockBalance> findForChange(UUID unitId, Collection<UUID> productIds);

    @Query("select count(b) > 0 from StockBalance b where b.product.id = :productId and b.quantity <> 0")
    boolean hasStock(UUID productId);

    @Query("select count(b) > 0 from StockBalance b where b.product.id = :productId and b.movements > 0")
    boolean hasMovements(UUID productId);

    @Query("""
            select coalesce(sum(b.quantity * b.averageCost), 0) from StockBalance b
            where b.unitId = :unitId and b.quantity > 0""")
    BigDecimal sumValue(UUID unitId);
}
