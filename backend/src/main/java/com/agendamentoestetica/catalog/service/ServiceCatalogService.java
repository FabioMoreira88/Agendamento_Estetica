package com.agendamentoestetica.catalog.service;

import com.agendamentoestetica.catalog.BookableService;
import com.agendamentoestetica.catalog.ResourceSummary;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.catalog.dto.ServiceDetails;
import com.agendamentoestetica.catalog.entity.Resource;
import com.agendamentoestetica.catalog.repository.OfferedServiceRepository;
import com.agendamentoestetica.catalog.repository.ResourceRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ServiceCatalogService implements ServiceCatalog {

    private final OfferedServiceRepository services;
    private final ResourceRepository resources;

    public ServiceCatalogService(OfferedServiceRepository services, ResourceRepository resources) {
        this.services = services;
        this.resources = resources;
    }

    @Override
    public List<ServiceSummary> findByIds(Collection<UUID> ids) {
        return ids.isEmpty()
                ? List.of()
                : services.findByIdInOrderByName(ids).stream()
                        .map(service -> new ServiceSummary(service.getId(), service.getName(), service.isActive()))
                        .toList();
    }

    @Override
    public List<BookableService> findBookable(Collection<UUID> ids) {
        return services.findAllById(ids).stream()
                .map(service -> {
                    ServiceDetails details = service.getDetails();
                    return new BookableService(
                            service.getId(),
                            details.name(),
                            details.durationMinutes(),
                            details.bufferMinutes(),
                            details.price(),
                            details.resourceTypeIds(),
                            service.isActive());
                })
                .toList();
    }

    @Override
    public List<ResourceSummary> findActiveResources(UUID unitId) {
        return resources.findByUnitIdAndActiveTrueOrderByName(unitId).stream()
                .map(ServiceCatalogService::toSummary)
                .toList();
    }

    @Override
    public List<ResourceSummary> findResourcesByIds(Collection<UUID> ids) {
        return resources.findAllById(ids).stream()
                .map(ServiceCatalogService::toSummary)
                .toList();
    }

    private static ResourceSummary toSummary(Resource resource) {
        return new ResourceSummary(
                resource.getId(), resource.getName(), resource.getType().getId());
    }
}
