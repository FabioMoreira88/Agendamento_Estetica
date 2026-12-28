package com.agendamentoestetica.stock.repository;

import com.agendamentoestetica.stock.entity.StockOperation;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StockOperationRepository extends JpaRepository<StockOperation, UUID> {

    Optional<StockOperation> findByRequestId(UUID requestId);

    /** Entradas em que nenhum dos produtos teve outra movimentação depois. */
    @Query("""
            select o.id from StockOperation o
            where o.id in :ids and o.kind = ENTRY and not exists (
                select 1 from StockMovement m join StockMovement later
                    on later.balance = m.balance and later.number > m.number and later.operation <> m.operation
                where m.operation = o)""")
    Set<UUID> findReversible(Collection<UUID> ids);
}
