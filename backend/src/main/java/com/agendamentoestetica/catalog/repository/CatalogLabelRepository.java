package com.agendamentoestetica.catalog.repository;

import com.agendamentoestetica.catalog.entity.CatalogLabel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
public interface CatalogLabelRepository<T extends CatalogLabel> extends JpaRepository<T, UUID> {

    /** Ignora maiúsculas e minúsculas. */
    Optional<T> findByCitextName(String name);

    List<T> findAllByOrderByName();
}
