package com.agendamentoestetica.finance.repository;

import com.agendamentoestetica.finance.entity.CashSession;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CashSessionRepository extends JpaRepository<CashSession, UUID>, JpaSpecificationExecutor<CashSession> {

    /** Quem movimenta espera a vez, para que nada entre no caixa durante o fechamento. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from CashSession s where s.id = :id")
    Optional<CashSession> findForChange(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from CashSession s where s.unitId = :unitId and s.closedAt is null")
    Optional<CashSession> findOpenForChange(UUID unitId);

    boolean existsByUnitIdAndClosedAtIsNull(UUID unitId);

    @Query("""
            select count(s) > 0 from CashSession s
            where s.unitId = :unitId and s.countedAmount <> s.expectedAmount and s.differenceReason is null""")
    boolean hasUnjustifiedDifference(UUID unitId);
}
