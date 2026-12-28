package com.agendamentoestetica.commission.repository;

import com.agendamentoestetica.commission.CommissionLedger;
import com.agendamentoestetica.commission.entity.CommissionPayout;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CommissionPayoutRepository
        extends JpaRepository<CommissionPayout, UUID>, JpaSpecificationExecutor<CommissionPayout> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from CommissionPayout p where p.id = :id")
    Optional<CommissionPayout> findForChange(UUID id);

    @Query("""
            select new com.agendamentoestetica.commission.CommissionLedger$DayTotal(p.unitId, p.paidOn, sum(p.amount))
            from CommissionPayout p
            where p.unitId in :unitIds and p.paidOn between :from and :to and p.reversedAt is null
            group by p.unitId, p.paidOn""")
    List<CommissionLedger.DayTotal> sumByDay(Collection<UUID> unitIds, LocalDate from, LocalDate to);
}
