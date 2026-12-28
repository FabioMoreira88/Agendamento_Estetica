package com.agendamentoestetica.professional.repository;

import com.agendamentoestetica.professional.entity.ScheduleBlock;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ScheduleBlockRepository extends JpaRepository<ScheduleBlock, UUID>, JpaSpecificationExecutor<ScheduleBlock> {}
