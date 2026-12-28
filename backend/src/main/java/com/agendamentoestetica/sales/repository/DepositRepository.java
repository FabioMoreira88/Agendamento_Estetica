package com.agendamentoestetica.sales.repository;

import com.agendamentoestetica.sales.entity.Deposit;
import com.agendamentoestetica.sales.enums.DepositStatus;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DepositRepository extends JpaRepository<Deposit, UUID> {

    List<Deposit> findByAppointmentIdOrderByReceivedAtAscIdAsc(UUID appointmentId);

    List<Deposit> findByAppointmentIdInAndStatus(Collection<UUID> appointmentIds, DepositStatus status);

    List<Deposit> findByClientIdInAndStatusOrderByReceivedAtDescIdDesc(
            Collection<UUID> clientIds, DepositStatus status);

    Optional<Deposit> findByRequestId(UUID requestId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Deposit d where d.id = :id")
    Optional<Deposit> findForChange(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select d from Deposit d
            where d.appointmentId = :appointmentId and d.status = HELD order by d.receivedAt, d.id""")
    List<Deposit> findHeldForChange(UUID appointmentId);

    /** O sinal vira receita no dia em que é retido, e não no dia em que foi pago. */
    @Query("""
            select coalesce(sum(d.amount), 0) from Deposit d
            where d.unitId in :unitIds and d.status = com.agendamentoestetica.sales.enums.DepositStatus.KEPT
                and d.settledAt >= :from and d.settledAt < :until""")
    BigDecimal sumKept(Collection<UUID> unitIds, Instant from, Instant until);
}
