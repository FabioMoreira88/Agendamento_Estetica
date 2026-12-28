package com.agendamentoestetica.catalog.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.catalog.entity.CatalogLabel;
import com.agendamentoestetica.catalog.entity.OfferedService;
import com.agendamentoestetica.catalog.entity.Resource;
import com.agendamentoestetica.catalog.repository.OfferedServiceRepository;
import com.agendamentoestetica.catalog.repository.ResourceRepository;
import com.agendamentoestetica.catalog.repository.ResourceTypeRepository;
import com.agendamentoestetica.catalog.repository.ServiceCategoryRepository;
import com.agendamentoestetica.shared.entity.BaseEntity;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.JpaRepository;

/** Nomes dos registros do catálogo para a consulta da auditoria. */
@Configuration(proxyBeanMethods = false)
public class CatalogNames {

    @Bean
    public EntityNames serviceCategoryNames(ServiceCategoryRepository categories) {
        return new RepositoryNames<>("service_category", categories, CatalogLabel::getName);
    }

    @Bean
    public EntityNames resourceTypeNames(ResourceTypeRepository types) {
        return new RepositoryNames<>("resource_type", types, CatalogLabel::getName);
    }

    @Bean
    public EntityNames serviceNames(OfferedServiceRepository services) {
        return new RepositoryNames<>("service", services, OfferedService::getName);
    }

    @Bean
    public EntityNames resourceNames(ResourceRepository resources) {
        return new RepositoryNames<>("resource", resources, Resource::getName);
    }

    private record RepositoryNames<T extends BaseEntity>(
            String entityType, JpaRepository<T, UUID> repository, Function<T, String> name) implements EntityNames {

        @Override
        public Map<UUID, String> findNames(Collection<UUID> ids) {
            return repository.findAllById(ids).stream().collect(Collectors.toMap(BaseEntity::getId, name));
        }
    }
}
