package com.agendamentoestetica.stock.repository;

import com.agendamentoestetica.stock.entity.ProductCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductCategoryRepository extends JpaRepository<ProductCategory, UUID> {

    /** Ignora maiúsculas e minúsculas. */
    @Query(value = "SELECT * FROM product_category WHERE name = CAST(:name AS citext)", nativeQuery = true)
    Optional<ProductCategory> findByCitextName(String name);

    List<ProductCategory> findAllByOrderByName();
}
