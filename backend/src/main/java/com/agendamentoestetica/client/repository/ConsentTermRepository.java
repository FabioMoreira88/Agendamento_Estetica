package com.agendamentoestetica.client.repository;

import com.agendamentoestetica.client.entity.ConsentTerm;
import com.agendamentoestetica.client.enums.ConsentType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ConsentTermRepository extends JpaRepository<ConsentTerm, UUID> {

    Optional<ConsentTerm> findFirstByTypeOrderByVersionDesc(ConsentType type);

    @Query("SELECT t FROM ConsentTerm t WHERE t.version ="
            + " (SELECT MAX(other.version) FROM ConsentTerm other WHERE other.type = t.type) ORDER BY t.type")
    List<ConsentTerm> findCurrent();
}
