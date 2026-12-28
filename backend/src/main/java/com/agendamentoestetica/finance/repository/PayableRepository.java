package com.agendamentoestetica.finance.repository;

import com.agendamentoestetica.finance.entity.Payable;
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

public interface PayableRepository extends JpaRepository<Payable, UUID>, JpaSpecificationExecutor<Payable> {

    /** Quanto vence em um dia, em uma unidade. */
    record DayTotal(UUID unitId, LocalDate dueOn, BigDecimal amount) {}

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payable p where p.id = :id")
    Optional<Payable> findForChange(UUID id);

    /** As contas em aberto criadas junto com outra, depois dela. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select p from Payable p
            where p.seriesId = :seriesId and p.seriesPosition > :position
                and p.status = com.agendamentoestetica.finance.enums.PayableStatus.OPEN
            order by p.id""")
    List<Payable> findFollowingForChange(UUID seriesId, int position);

    @Query("""
            select new com.agendamentoestetica.finance.repository.PayableRepository$DayTotal(
                p.unitId, p.dueOn, sum(p.amount))
            from Payable p
            where p.status = com.agendamentoestetica.finance.enums.PayableStatus.OPEN and p.unitId in :unitIds
            group by p.unitId, p.dueOn""")
    List<DayTotal> sumOpen(Collection<UUID> unitIds);
}
