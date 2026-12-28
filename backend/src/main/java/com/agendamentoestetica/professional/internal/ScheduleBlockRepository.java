package com.agendamentoestetica.professional.internal;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

interface ScheduleBlockRepository extends JpaRepository<ScheduleBlock, UUID>, JpaSpecificationExecutor<ScheduleBlock> {}
