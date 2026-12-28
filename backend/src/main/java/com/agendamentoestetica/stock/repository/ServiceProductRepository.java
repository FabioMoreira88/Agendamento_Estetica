package com.agendamentoestetica.stock.repository;

import com.agendamentoestetica.stock.entity.ServiceProduct;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ServiceProductRepository extends JpaRepository<ServiceProduct, UUID> {

    @Query("select s from ServiceProduct s join fetch s.product p where s.serviceId in :serviceIds order by p.name")
    List<ServiceProduct> findByServices(Collection<UUID> serviceIds);
}
