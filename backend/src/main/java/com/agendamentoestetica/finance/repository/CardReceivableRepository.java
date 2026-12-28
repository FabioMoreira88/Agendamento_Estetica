package com.agendamentoestetica.finance.repository;

import com.agendamentoestetica.finance.entity.CardReceivable;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CardReceivableRepository
        extends JpaRepository<CardReceivable, UUID>, JpaSpecificationExecutor<CardReceivable> {

    /** Quanto deve cair em um dia, em uma unidade. */
    record DayTotal(UUID unitId, LocalDate dueOn, BigDecimal net) {}

    /** Sempre na ordem dos ids, para que duas conferências ao mesmo tempo não travem uma à outra. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from CardReceivable r where r.id in :ids order by r.id")
    List<CardReceivable> findAllForChange(Collection<UUID> ids);

    /** As parcelas de um pagamento. Os ids seguem a ordem das parcelas. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from CardReceivable r where r.sourceId = :sourceId order by r.id")
    List<CardReceivable> findBySourceForChange(UUID sourceId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from CardReceivable r where r.settlementId = :settlementId order by r.id")
    List<CardReceivable> findBySettlementForChange(UUID settlementId);

    @Query("""
            select new com.agendamentoestetica.finance.repository.CardReceivableRepository$DayTotal(
                r.unitId, r.dueOn, sum(r.gross - r.refunded - r.fee))
            from CardReceivable r
            where r.settlementId is null and r.unitId in :unitIds
            group by r.unitId, r.dueOn""")
    List<DayTotal> sumPending(Collection<UUID> unitIds);

    @Query("""
            select coalesce(sum(r.fee), 0) from CardReceivable r
            where r.unitId in :unitIds and r.soldAt >= :from and r.soldAt < :until""")
    BigDecimal sumFees(Collection<UUID> unitIds, Instant from, Instant until);
}
