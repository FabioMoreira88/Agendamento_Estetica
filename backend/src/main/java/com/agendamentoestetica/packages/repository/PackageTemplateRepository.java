package com.agendamentoestetica.packages.repository;

import com.agendamentoestetica.packages.entity.PackageTemplate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PackageTemplateRepository extends JpaRepository<PackageTemplate, UUID> {

    List<PackageTemplate> findAllByOrderByName();

    /** Ignora maiúsculas e minúsculas. */
    @Query(value = "SELECT * FROM package_template WHERE name = CAST(:name AS citext)", nativeQuery = true)
    Optional<PackageTemplate> findByCitextName(String name);
}
