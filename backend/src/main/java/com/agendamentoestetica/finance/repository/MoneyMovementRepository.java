package com.agendamentoestetica.finance.repository;

import com.agendamentoestetica.finance.entity.MoneyMovement;
import com.agendamentoestetica.finance.enums.MovementType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MoneyMovementRepository extends JpaRepository<MoneyMovement, UUID> {

    List<MoneyMovement> findBySessionIdOrderByOccurredAtDescIdDesc(UUID sessionId);

    Optional<MoneyMovement> findByTypeAndSourceId(MovementType type, UUID sourceId);

    @Query("""
            select coalesce(sum(m.amount), 0) from MoneyMovement m
            where m.sessionId = :sessionId and m.method = com.agendamentoestetica.sales.enums.PaymentMethod.CASH""")
    BigDecimal sumCash(UUID sessionId);
}
