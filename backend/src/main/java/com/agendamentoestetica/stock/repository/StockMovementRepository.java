package com.agendamentoestetica.stock.repository;

import com.agendamentoestetica.stock.entity.StockMovement;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface StockMovementRepository
        extends JpaRepository<StockMovement, UUID>, JpaSpecificationExecutor<StockMovement> {

    @Query("""
            select m from StockMovement m join fetch m.balance b join fetch b.product left join fetch m.lot
            where m.operation.id = :operationId order by m.id""")
    List<StockMovement> findByOperation(UUID operationId);

    @Query("select m from StockMovement m where m.balance.id = :balanceId and m.number = :number")
    Optional<StockMovement> findByNumber(UUID balanceId, int number);
}
