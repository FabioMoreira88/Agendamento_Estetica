package com.agendamentoestetica.finance.repository;

import com.agendamentoestetica.finance.entity.Payable;
import com.agendamentoestetica.finance.enums.ExpenseKind;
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

    /** Quanto vence ou foi pago em um dia, em uma unidade. */
    record DayTotal(UUID unitId, LocalDate day, BigDecimal amount) {}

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

    @Query("""
            select new com.agendamentoestetica.finance.repository.PayableRepository$DayTotal(
                p.unitId, y.paidOn, sum(y.amount))
            from Payable p join p.payments y
            where p.unitId in :unitIds and y.paidOn between :from and :to and y.reversedAt is null
            group by p.unitId, y.paidOn""")
    List<DayTotal> sumPaid(Collection<UUID> unitIds, LocalDate from, LocalDate to);

    record KindTotal(ExpenseKind kind, BigDecimal amount) {}

    /** Despesas de um mês, pelo valor pago ou, se ainda em aberto, pelo valor da conta. */
    @Query("""
            select new com.agendamentoestetica.finance.repository.PayableRepository$KindTotal(
                c.kind, sum(coalesce(y.amount, p.amount)))
            from Payable p
            join ExpenseCategory c on c.id = p.categoryId
            left join p.payments y on y.reversedAt is null
            where p.unitId in :unitIds and p.referenceMonth = :firstDay
                and p.status <> com.agendamentoestetica.finance.enums.PayableStatus.CANCELLED
            group by c.kind""")
    List<KindTotal> sumByKind(Collection<UUID> unitIds, LocalDate firstDay);
}
