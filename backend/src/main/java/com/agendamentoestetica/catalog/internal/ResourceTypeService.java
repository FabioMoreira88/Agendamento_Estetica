package com.agendamentoestetica.catalog.internal;

import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.shared.ApiException;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class ResourceTypeService extends CatalogLabelService<ResourceType> {

    private final OfferedServiceRepository services;
    private final ResourceRepository resources;

    ResourceTypeService(
            ResourceTypeRepository types,
            OfferedServiceRepository services,
            ResourceRepository resources,
            AuditTrail audit) {
        super(types, audit);
        this.services = services;
        this.resources = resources;
    }

    @Override
    protected String entityType() {
        return "resource_type";
    }

    @Override
    protected ResourceType newLabel(String name) {
        return new ResourceType(name);
    }

    @Override
    protected void requireUnused(UUID id) {
        if (services.existsActiveUsingResourceType(id) || resources.existsByTypeIdAndActiveTrue(id)) {
            throw ApiException.conflict("Este tipo ainda é usado por serviços, salas ou equipamentos ativos.");
        }
    }
}
