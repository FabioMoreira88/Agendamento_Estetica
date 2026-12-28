package com.agendamentoestetica.scheduling.repository;

import com.agendamentoestetica.scheduling.entity.WaitlistEntry;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WaitlistRepository extends JpaRepository<WaitlistEntry, UUID> {

    @Query("SELECT e FROM WaitlistEntry e WHERE :everyUnit = true OR e.unitId IN :unitIds")
    Page<WaitlistEntry> search(boolean everyUnit, Collection<UUID> unitIds, Pageable pageable);

    /** Quem aceita ser atendido neste dia, por ordem de chegada. */
    @Query("""
            select e from WaitlistEntry e
            where e.unitId = :unitId and :date between e.firstDate and e.lastDate
            order by e.createdAt, e.id""")
    List<WaitlistEntry> findWaitingFor(UUID unitId, LocalDate date);
}
