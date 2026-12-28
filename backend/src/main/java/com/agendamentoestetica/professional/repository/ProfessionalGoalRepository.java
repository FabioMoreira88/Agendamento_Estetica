package com.agendamentoestetica.professional.repository;

import com.agendamentoestetica.professional.entity.ProfessionalGoal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfessionalGoalRepository extends JpaRepository<ProfessionalGoal, UUID> {

    /** A meta que vale em um mês. */
    Optional<ProfessionalGoal> findFirstByProfessionalIdAndUnitIdAndStartsOnLessThanEqualOrderByStartsOnDesc(
            UUID professionalId, UUID unitId, LocalDate month);
}
