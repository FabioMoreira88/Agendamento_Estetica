package com.agendamentoestetica.sales.internal;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface DepositRepository extends JpaRepository<Deposit, UUID> {

    List<Deposit> findByAppointmentIdOrderByReceivedAtAscIdAsc(UUID appointmentId);

    Optional<Deposit> findByRequestId(UUID requestId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Deposit d where d.id = :id")
    Optional<Deposit> findForChange(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select d from Deposit d
            where d.appointmentId = :appointmentId and d.status = HELD order by d.receivedAt, d.id""")
    List<Deposit> findHeldForChange(UUID appointmentId);
}
