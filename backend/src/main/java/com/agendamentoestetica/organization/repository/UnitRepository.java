package com.agendamentoestetica.organization.repository;

import com.agendamentoestetica.organization.entity.Unit;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UnitRepository extends JpaRepository<Unit, UUID> {

    /**
     * Ignora maiúsculas e minúsculas. O cast é necessário: sem ele o PostgreSQL compara a coluna citext como texto
     * comum.
     */
    @Query(value = "SELECT * FROM unit WHERE name = CAST(:name AS citext)", nativeQuery = true)
    Optional<Unit> findByName(String name);

    Page<Unit> findByActive(boolean active, Pageable pageable);

    List<Unit> findByIdInOrderByName(Collection<UUID> ids);

    List<Unit> findByActiveTrueOrderByName();
}
