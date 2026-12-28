package com.agendamentoestetica.catalog.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.Query;

interface ServiceCategoryRepository extends CatalogLabelRepository<ServiceCategory> {

    @Override
    @Query(value = "SELECT * FROM service_category WHERE name = CAST(:name AS citext)", nativeQuery = true)
    Optional<ServiceCategory> findByCitextName(String name);
}
