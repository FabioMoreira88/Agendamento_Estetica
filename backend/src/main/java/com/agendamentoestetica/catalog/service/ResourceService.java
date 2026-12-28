package com.agendamentoestetica.catalog.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.dto.ResourceDtos;
import com.agendamentoestetica.catalog.dto.ServiceDtos;
import com.agendamentoestetica.catalog.entity.CatalogLabel;
import com.agendamentoestetica.catalog.entity.Resource;
import com.agendamentoestetica.catalog.entity.ResourceType;
import com.agendamentoestetica.catalog.repository.ResourceRepository;
import com.agendamentoestetica.catalog.repository.ResourceTypeRepository;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceService {

    private static final String ENTITY_TYPE = "resource";
    private static final Sort BY_NAME = Sort.by("name", "id");

    private final ResourceRepository resources;
    private final ResourceTypeRepository types;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public ResourceService(
            ResourceRepository resources, ResourceTypeRepository types, UnitDirectory units, AuditTrail audit) {
        this.resources = resources;
        this.types = types;
        this.units = units;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<ResourceDtos.Response> list(UUID unitId, Boolean active, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(CatalogPermissions.READ);
        Set<UUID> unitIds = scope.unitIds();
        if (unitId != null) {
            unitIds = scope.includes(unitId) ? Set.of(unitId) : Set.of();
        }
        boolean everyUnit = scope.everywhere() && unitId == null;
        Page<Resource> found = resources.search(everyUnit, unitIds, active, PageRequest.of(page, size, BY_NAME));
        Map<UUID, String> unitNames =
                units
                        .findByIds(found.stream().map(Resource::getUnitId).collect(Collectors.toSet()))
                        .stream()
                        .collect(Collectors.toMap(UnitSummary::id, UnitSummary::name));
        return PageResponse.of(found, resource -> toResponse(resource, unitNames.get(resource.getUnitId())));
    }

    @Transactional
    public ResourceDtos.Response create(ResourceDtos.CreateRequest request) {
        UUID unitId = request.unitId();
        requireManageable(unitId);
        UnitSummary unit = units.findByIds(List.of(unitId)).stream()
                .filter(UnitSummary::active)
                .findFirst()
                .orElseThrow(() -> ApiException.invalid("Escolha uma unidade ativa."));
        ResourceType type = types.findById(request.typeId())
                .filter(CatalogLabel::isActive)
                .orElseThrow(() -> ApiException.invalid("Escolha um tipo ativo."));
        String name = request.name().strip();
        requireFreeName(unitId, name, null);
        Resource resource = resources.saveAndFlush(new Resource(unitId, type, name));
        audit.record(new AuditEntry(
                "resource.created", ENTITY_TYPE, resource.getId(), unitId, AuditChanges.created(state(resource))));
        return toResponse(resource, unit.name());
    }

    @Transactional
    public ResourceDtos.Response update(UUID id, ResourceDtos.UpdateRequest request) {
        UnitScope scope = CurrentUser.requireScope(CatalogPermissions.MANAGE_RESOURCES);
        Resource resource = resources
                .findById(id)
                .filter(found -> scope.includes(found.getUnitId()))
                .orElseThrow(() -> ApiException.notFound("Sala ou equipamento não encontrado."));
        resource.requireVersion(request.version());
        Map<String, Object> before = state(resource);
        String name = request.name() == null ? resource.getName() : request.name().strip();
        requireFreeName(resource.getUnitId(), name, id);
        boolean active = request.active() == null ? resource.isActive() : request.active();
        if (active && !resource.isActive() && !resource.getType().isActive()) {
            throw ApiException.conflict("Reative primeiro o tipo desta sala ou equipamento.");
        }
        resource.update(name, active);
        resources.flush();
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(resource));
        if (!changes.isEmpty()) {
            audit.record(new AuditEntry("resource.updated", ENTITY_TYPE, id, resource.getUnitId(), changes));
        }
        return toResponse(
                resource, units.findByIds(List.of(resource.getUnitId())).getFirst().name());
    }

    private static void requireManageable(UUID unitId) {
        if (!CurrentUser.requireScope(CatalogPermissions.MANAGE_RESOURCES).includes(unitId)) {
            throw ApiException.forbidden("Você não tem permissão nesta unidade.");
        }
    }

    private void requireFreeName(UUID unitId, String name, UUID ownId) {
        resources
                .findByUnitIdAndCitextName(unitId, name)
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw ApiException.conflict("Já existe uma sala ou equipamento com este nome na unidade.");
                });
    }

    private static Map<String, Object> state(Resource resource) {
        return Map.of(
                "name", resource.getName(),
                "resourceType", resource.getType().getName(),
                "active", resource.isActive());
    }

    private static ResourceDtos.Response toResponse(Resource resource, String unitName) {
        ResourceType type = resource.getType();
        return new ResourceDtos.Response(
                resource.getId(),
                resource.getUnitId(),
                unitName,
                new ServiceDtos.LabelReference(type.getId(), type.getName()),
                resource.getName(),
                resource.isActive(),
                resource.getVersion());
    }
}
