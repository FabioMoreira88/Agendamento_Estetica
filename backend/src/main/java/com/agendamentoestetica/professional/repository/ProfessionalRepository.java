package com.agendamentoestetica.professional.repository;

import com.agendamentoestetica.professional.entity.Professional;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProfessionalRepository extends JpaRepository<Professional, UUID>, JpaSpecificationExecutor<Professional> {

    Optional<Professional> findByUserId(UUID userId);
}
