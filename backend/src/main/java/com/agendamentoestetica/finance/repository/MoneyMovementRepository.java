package com.agendamentoestetica.finance.repository;

import com.agendamentoestetica.finance.entity.MoneyMovement;
import com.agendamentoestetica.finance.enums.MovementType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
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

    /** O que entrou e o que foi devolvido aos clientes em um dia. */
    interface DayTotal {

        UUID getUnitId();

        LocalDate getDay();

        BigDecimal getReceived();

        BigDecimal getReturned();
    }

    /**
     * Sem o que passa pela operadora do cartão, que cai depois, e sem suprimentos e sangrias, que só mudam o dinheiro
     * de lugar.
     *
     * @param zone fuso de todas estas unidades
     */
    @Query(value = """
            SELECT unit_id AS "unitId", day AS "day",
                   coalesce(sum(amount) FILTER (WHERE amount > 0), 0) AS "received",
                   coalesce(-sum(amount) FILTER (WHERE amount < 0), 0) AS "returned"
            FROM (
                SELECT unit_id, amount, CAST(timezone(:zone, occurred_at) AS date) AS day
                FROM money_movement
                WHERE unit_id IN (:unitIds) AND occurred_at >= :from AND occurred_at < :until
                  AND method IN ('CASH', 'PIX', 'BANK_TRANSFER') AND type NOT IN ('SUPPLY', 'WITHDRAWAL')
            ) movement
            GROUP BY unit_id, day""", nativeQuery = true)
    List<DayTotal> sumByDay(Collection<UUID> unitIds, String zone, Instant from, Instant until);
}
