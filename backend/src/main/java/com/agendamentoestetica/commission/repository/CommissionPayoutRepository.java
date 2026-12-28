package com.agendamentoestetica.commission.repository;

import com.agendamentoestetica.commission.entity.CommissionPayout;
import jakarta.persistence.LockModeType;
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
}
