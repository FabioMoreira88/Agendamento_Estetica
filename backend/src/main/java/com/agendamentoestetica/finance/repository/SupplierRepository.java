package com.agendamentoestetica.finance.repository;

import com.agendamentoestetica.finance.entity.Supplier;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface SupplierRepository extends JpaRepository<Supplier, UUID>, JpaSpecificationExecutor<Supplier> {

    /** Ignora maiúsculas e minúsculas. */
    @Query(value = "SELECT * FROM supplier WHERE name = CAST(:name AS citext)", nativeQuery = true)
    Optional<Supplier> findByCitextName(String name);
}
