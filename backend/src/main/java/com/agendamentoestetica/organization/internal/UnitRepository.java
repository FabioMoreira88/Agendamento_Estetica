package com.agendamentoestetica.organization.internal;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface UnitRepository extends JpaRepository<Unit, UUID> {

    /** A coluna é citext, então a comparação ignora maiúsculas e minúsculas. */
    Optional<Unit> findByName(String name);

    Page<Unit> findByActive(boolean active, Pageable pageable);
}
