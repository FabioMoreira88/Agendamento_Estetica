package com.agendamentoestetica.catalog.repository;

import com.agendamentoestetica.catalog.entity.Resource;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ResourceRepository extends JpaRepository<Resource, UUID> {

    /** Ignora maiúsculas e minúsculas. */
    @Query(
            value = "SELECT * FROM resource WHERE unit_id = :unitId AND name = CAST(:name AS citext)",
            nativeQuery = true)
    Optional<Resource> findByUnitIdAndCitextName(UUID unitId, String name);

    List<Resource> findByUnitIdAndActiveTrueOrderByName(UUID unitId);

    boolean existsByTypeIdAndActiveTrue(UUID typeId);

    @EntityGraph(attributePaths = "type")
    @Query("SELECT r FROM Resource r WHERE (:everyUnit = true OR r.unitId IN :unitIds)"
            + " AND (:active IS NULL OR r.active = :active)")
    Page<Resource> search(boolean everyUnit, Collection<UUID> unitIds, Boolean active, Pageable pageable);
}
