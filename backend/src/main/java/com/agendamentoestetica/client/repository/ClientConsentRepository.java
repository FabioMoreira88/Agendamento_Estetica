package com.agendamentoestetica.client.repository;

import com.agendamentoestetica.client.entity.ClientConsent;
import com.agendamentoestetica.client.enums.ConsentType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientConsentRepository extends JpaRepository<ClientConsent, UUID> {

    @EntityGraph(attributePaths = "term")
    List<ClientConsent> findByClientIdOrderByGrantedAtDesc(UUID clientId);

    Optional<ClientConsent> findByClientIdAndTypeAndRevokedAtIsNull(UUID clientId, ConsentType type);
}
