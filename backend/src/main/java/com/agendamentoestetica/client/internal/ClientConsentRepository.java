package com.agendamentoestetica.client.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface ClientConsentRepository extends JpaRepository<ClientConsent, UUID> {

    @EntityGraph(attributePaths = "term")
    List<ClientConsent> findByClientIdOrderByGrantedAtDesc(UUID clientId);

    Optional<ClientConsent> findByClientIdAndTypeAndRevokedAtIsNull(UUID clientId, ConsentType type);
}
