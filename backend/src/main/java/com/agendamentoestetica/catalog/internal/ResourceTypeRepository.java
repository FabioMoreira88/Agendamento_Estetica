package com.agendamentoestetica.catalog.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.Query;

interface ResourceTypeRepository extends CatalogLabelRepository<ResourceType> {

    @Override
    @Query(value = "SELECT * FROM resource_type WHERE name = CAST(:name AS citext)", nativeQuery = true)
    Optional<ResourceType> findByCitextName(String name);
}
