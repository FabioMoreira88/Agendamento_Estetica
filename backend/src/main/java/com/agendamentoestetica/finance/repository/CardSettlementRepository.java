package com.agendamentoestetica.finance.repository;

import com.agendamentoestetica.finance.entity.CardSettlement;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CardSettlementRepository
        extends JpaRepository<CardSettlement, UUID>, JpaSpecificationExecutor<CardSettlement> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from CardSettlement s where s.id = :id")
    Optional<CardSettlement> findForChange(UUID id);

    /** Quanto a operadora depositou em um dia, em uma unidade. */
    record DayTotal(UUID unitId, LocalDate receivedOn, BigDecimal amount) {}

    @Query("""
            select new com.agendamentoestetica.finance.repository.CardSettlementRepository$DayTotal(
                s.unitId, s.receivedOn, sum(s.receivedAmount))
            from CardSettlement s
            where s.unitId in :unitIds and s.receivedOn between :from and :to and s.reversedAt is null
            group by s.unitId, s.receivedOn""")
    List<DayTotal> sumByDay(Collection<UUID> unitIds, LocalDate from, LocalDate to);

    /** Quanto a operadora depositou a menos do que o esperado. Negativo quando depositou a mais. */
    @Query("""
            select coalesce(sum(s.expectedAmount - s.receivedAmount), 0) from CardSettlement s
            where s.unitId in :unitIds and s.receivedOn between :from and :to and s.reversedAt is null""")
    BigDecimal sumShortfall(Collection<UUID> unitIds, LocalDate from, LocalDate to);
}
