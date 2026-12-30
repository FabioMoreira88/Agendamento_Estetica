package com.agendamentoestetica.packages.repository;

import com.agendamentoestetica.packages.entity.PackageTemplate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PackageTemplateRepository extends JpaRepository<PackageTemplate, UUID> {

    List<PackageTemplate> findByUnitIdInOrderByName(Collection<UUID> unitIds);

    /** Ignora maiúsculas e minúsculas. */
    @Query(
            value = "SELECT * FROM package_template WHERE unit_id = :unitId AND name = CAST(:name AS citext)",
            nativeQuery = true)
    Optional<PackageTemplate> findByCitextName(UUID unitId, String name);
}
