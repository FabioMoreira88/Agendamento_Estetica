package com.agendamentoestetica.stock.repository;

import com.agendamentoestetica.stock.entity.Product;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {

    /** Ignora maiúsculas e minúsculas. */
    @Query(value = "SELECT * FROM product WHERE name = CAST(:name AS citext)", nativeQuery = true)
    Optional<Product> findByCitextName(String name);

    /** Impede que os produtos sejam editados até o fim da transação atual. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select p from Product p where p.id in :ids order by p.id")
    List<Product> findForUse(Collection<UUID> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findForChange(UUID id);
}
