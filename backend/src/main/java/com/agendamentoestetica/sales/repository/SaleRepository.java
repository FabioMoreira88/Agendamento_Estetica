package com.agendamentoestetica.sales.repository;

import com.agendamentoestetica.sales.entity.Sale;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface SaleRepository extends JpaRepository<Sale, UUID>, JpaSpecificationExecutor<Sale> {

    /** Quem mexe em valores espera a vez, para que dois pagamentos ao mesmo tempo não passem do total. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sale s where s.id = :id")
    Optional<Sale> findForChange(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sale s where s.appointmentId = :appointmentId")
    Optional<Sale> findByAppointmentForChange(UUID appointmentId);
}
