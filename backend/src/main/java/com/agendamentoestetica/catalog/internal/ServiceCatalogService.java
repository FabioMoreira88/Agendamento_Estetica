package com.agendamentoestetica.catalog.internal;

import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ServiceCatalogService implements ServiceCatalog {

    private final OfferedServiceRepository services;

    ServiceCatalogService(OfferedServiceRepository services) {
        this.services = services;
    }

    @Override
    public List<ServiceSummary> findByIds(Collection<UUID> ids) {
        return ids.isEmpty()
                ? List.of()
                : services.findByIdInOrderByName(ids).stream()
                        .map(service -> new ServiceSummary(service.getId(), service.getName(), service.isActive()))
                        .toList();
    }
}
