package com.agendamentoestetica.catalog.internal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

interface OfferedServiceRepository
        extends JpaRepository<OfferedService, UUID>, JpaSpecificationExecutor<OfferedService> {

    /** Ignora maiúsculas e minúsculas. */
    @Query(value = "SELECT * FROM service WHERE name = CAST(:name AS citext)", nativeQuery = true)
    Optional<OfferedService> findByCitextName(String name);

    List<OfferedService> findByIdInOrderByName(Collection<UUID> ids);

    boolean existsByCategoryIdAndActiveTrue(UUID categoryId);

    @Query("SELECT COUNT(s) > 0 FROM OfferedService s WHERE s.active AND :typeId MEMBER OF s.resourceTypeIds")
    boolean existsActiveUsingResourceType(UUID typeId);
}
