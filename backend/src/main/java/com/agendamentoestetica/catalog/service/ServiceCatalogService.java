package com.agendamentoestetica.catalog.service;

import com.agendamentoestetica.catalog.BookableService;
import com.agendamentoestetica.catalog.OnlineService;
import com.agendamentoestetica.catalog.ResourceSummary;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceCommission;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.catalog.dto.ServiceDetails;
import com.agendamentoestetica.catalog.entity.OfferedService;
import com.agendamentoestetica.catalog.entity.Resource;
import com.agendamentoestetica.catalog.entity.ServiceCategory;
import com.agendamentoestetica.catalog.entity.ServiceCosts;
import com.agendamentoestetica.catalog.repository.OfferedServiceRepository;
import com.agendamentoestetica.catalog.repository.ResourceRepository;
import com.agendamentoestetica.catalog.repository.ServiceCategoryRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ServiceCatalogService implements ServiceCatalog {

    private final OfferedServiceRepository services;
    private final ResourceRepository resources;
    private final ServiceCategoryRepository categories;

    public ServiceCatalogService(
            OfferedServiceRepository services, ResourceRepository resources, ServiceCategoryRepository categories) {
        this.services = services;
        this.resources = resources;
        this.categories = categories;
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
    public List<OnlineService> findOnline() {
        List<OfferedService> found = services.findByActiveTrueAndOnlineBookingTrueOrderByName();
        Map<UUID, String> categoryNames = findCategoryNames(found.stream()
                .map(service -> service.getDetails().categoryId())
                .collect(Collectors.toSet()));
        return found.stream()
                .map(service -> {
                    ServiceDetails details = service.getDetails();
                    return new OnlineService(
                            service.getId(),
                            details.name(),
                            details.description(),
                            categoryNames.get(details.categoryId()),
                            details.durationMinutes(),
                            details.price());
                })
                .toList();
    }

    @Override
    public List<ServiceCommission> findCommissions(Collection<UUID> ids) {
        return services.findAllById(ids).stream()
                .map(service -> {
                    ServiceDetails details = service.getDetails();
                    ServiceCosts costs = details.costs();
                    return new ServiceCommission(
                            service.getId(),
                            details.categoryId(),
                            costs == null ? null : costs.commissionType(),
                            costs == null ? null : costs.commissionValue());
                })
                .toList();
    }

    @Override
    public Map<UUID, String> findCategoryNames(Collection<UUID> ids) {
        return categories.findAllById(ids).stream()
                .collect(Collectors.toMap(ServiceCategory::getId, ServiceCategory::getName));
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
