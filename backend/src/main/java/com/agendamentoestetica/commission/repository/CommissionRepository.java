package com.agendamentoestetica.commission.repository;

import com.agendamentoestetica.commission.entity.Commission;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Trava sempre na ordem dos ids, para que duas operações ao mesmo tempo não esperem uma pela outra. */
public interface CommissionRepository extends JpaRepository<Commission, UUID>, JpaSpecificationExecutor<Commission> {

    /** Totais de um profissional em uma unidade. */
    record ProfessionalTotal(
            UUID unitId, UUID professionalId, BigDecimal payable, BigDecimal waiting, long withoutRule) {}

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Commission c where c.saleItemId in :saleItemIds order by c.id")
    List<Commission> findBySaleItemsForChange(Collection<UUID> saleItemIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Commission c where c.packageSessionId in :sessionIds order by c.id")
    List<Commission> findBySessionsForChange(Collection<UUID> sessionIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Commission c where c.id in :ids order by c.id")
    List<Commission> findAllForChange(Collection<UUID> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select c from Commission c
            where c.unitId = :unitId and c.professionalId = :professionalId and c.performedOn <= :until
                and c.due <> c.paidOut
            order by c.id""")
    List<Commission> findPayableForChange(UUID unitId, UUID professionalId, LocalDate until);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Commission c where c.unitId = :unitId and c.source is null order by c.id")
    List<Commission> findWithoutRuleForChange(UUID unitId);

    @Query("""
            select new com.agendamentoestetica.commission.repository.CommissionRepository$ProfessionalTotal(
                c.unitId, c.professionalId, sum(c.due - c.paidOut), sum(c.amount - c.due),
                sum(case when c.source is null then 1L else 0L end))
            from Commission c
            where c.unitId in :unitIds and c.performedOn <= :until
                and (c.source is null or c.due <> c.paidOut or c.due <> c.amount)
            group by c.unitId, c.professionalId""")
    List<ProfessionalTotal> sumOpen(Collection<UUID> unitIds, LocalDate until);

    @Query("""
            select coalesce(sum(c.amount), 0) from Commission c
            where c.unitId in :unitIds and c.performedOn between :from and :to""")
    BigDecimal sumEarned(Collection<UUID> unitIds, LocalDate from, LocalDate to);

    @Query("select coalesce(sum(c.due - c.paidOut), 0) from Commission c where c.unitId in :unitIds")
    BigDecimal sumPayable(Collection<UUID> unitIds);
}
