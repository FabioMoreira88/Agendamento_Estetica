package com.agendamentoestetica.catalog.internal;

import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.shared.ApiException;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class ServiceCategoryService extends CatalogLabelService<ServiceCategory> {

    private final OfferedServiceRepository services;

    ServiceCategoryService(
            ServiceCategoryRepository categories, OfferedServiceRepository services, AuditTrail audit) {
        super(categories, audit);
        this.services = services;
    }

    @Override
    protected String entityType() {
        return "service_category";
    }

    @Override
    protected ServiceCategory newLabel(String name) {
        return new ServiceCategory(name);
    }

    @Override
    protected void requireUnused(UUID id) {
        if (services.existsByCategoryIdAndActiveTrue(id)) {
            throw ApiException.conflict("Esta categoria tem serviços ativos. Mude ou desative os serviços primeiro.");
        }
    }
}
