package com.agendamentoestetica.stock.repository;

import com.agendamentoestetica.stock.entity.StockLot;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StockLotRepository extends JpaRepository<StockLot, UUID> {

    /** Os que ainda têm produto, começando pelo que vence antes. */
    @Query("select l from StockLot l where l.balanceId in :balanceIds and l.quantity > 0 order by l.expiresOn, l.id")
    List<StockLot> findHeld(Collection<UUID> balanceIds);

    List<StockLot> findByBalanceIdAndExpiresOn(UUID balanceId, LocalDate expiresOn);
}
