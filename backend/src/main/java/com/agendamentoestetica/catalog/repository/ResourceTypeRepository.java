package com.agendamentoestetica.catalog.repository;

import com.agendamentoestetica.catalog.entity.ResourceType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;

public interface ResourceTypeRepository extends CatalogLabelRepository<ResourceType> {

    @Override
    @Query(value = "SELECT * FROM resource_type WHERE name = CAST(:name AS citext)", nativeQuery = true)
    Optional<ResourceType> findByCitextName(String name);
}
