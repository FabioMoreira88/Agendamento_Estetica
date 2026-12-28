package com.agendamentoestetica.catalog.service;

import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.entity.ServiceCategory;
import com.agendamentoestetica.catalog.repository.OfferedServiceRepository;
import com.agendamentoestetica.catalog.repository.ServiceCategoryRepository;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ServiceCategoryService extends CatalogLabelService<ServiceCategory> {

    private final OfferedServiceRepository services;

    public ServiceCategoryService(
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
