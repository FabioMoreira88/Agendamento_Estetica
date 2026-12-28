package com.agendamentoestetica.health.internal;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface HealthRecordRepository extends JpaRepository<HealthRecord, UUID> {

    List<HealthRecord> findByClientIdOrderByVersionDesc(UUID clientId);

    @Modifying
    @Query("delete from HealthRecord r where r.clientId = :clientId")
    int eraseByClientId(UUID clientId);
}
