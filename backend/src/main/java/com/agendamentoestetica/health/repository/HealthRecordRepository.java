package com.agendamentoestetica.health.repository;

import com.agendamentoestetica.health.entity.HealthRecord;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface HealthRecordRepository extends JpaRepository<HealthRecord, UUID> {

    List<HealthRecord> findByClientIdOrderByVersionDesc(UUID clientId);

    @Modifying
    @Query("delete from HealthRecord r where r.clientId = :clientId")
    int eraseByClientId(UUID clientId);

    boolean existsByClientId(UUID clientId);
}
