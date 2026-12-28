package com.agendamentoestetica.catalog.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.dto.ServiceDetails;
import com.agendamentoestetica.catalog.dto.ServiceDtos;
import com.agendamentoestetica.catalog.entity.CatalogLabel;
import com.agendamentoestetica.catalog.entity.OfferedService;
import com.agendamentoestetica.catalog.entity.ResourceType;
import com.agendamentoestetica.catalog.entity.ServiceCategory;
import com.agendamentoestetica.catalog.entity.ServiceCosts;
import com.agendamentoestetica.catalog.repository.OfferedServiceRepository;
import com.agendamentoestetica.catalog.repository.ResourceTypeRepository;
import com.agendamentoestetica.catalog.repository.ServiceCategoryRepository;
import com.agendamentoestetica.catalog.specification.ServiceFilter;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OfferedServiceService {

    private static final String ENTITY_TYPE = "service";
    private static final Sort BY_NAME = Sort.by("name", "id");

    private final OfferedServiceRepository services;
    private final ServiceCategoryRepository categories;
    private final ResourceTypeRepository types;
    private final AuditTrail audit;

    public OfferedServiceService(
            OfferedServiceRepository services,
            ServiceCategoryRepository categories,
            ResourceTypeRepository types,
            AuditTrail audit) {
        this.services = services;
        this.categories = categories;
        this.types = types;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<ServiceDtos.Response> list(ServiceFilter filter, int page, int size) {
        CurrentUser.requireScope(CatalogPermissions.READ);
        Page<OfferedService> found =
                services.findAll(filter.toSpecification(), PageRequest.of(page, size, BY_NAME));
        List<ServiceDetails> details =
                found.stream().map(OfferedService::getDetails).toList();
        Map<UUID, ServiceCategory> categoriesById = byId(categories.findAllById(
                details.stream().map(ServiceDetails::categoryId).collect(Collectors.toSet())));
        Map<UUID, ResourceType> typesById = byId(types.findAllById(details.stream()
                .flatMap(service -> service.resourceTypeIds().stream())
                .collect(Collectors.toSet())));
        return PageResponse.of(found, service -> toResponse(service, categoriesById, typesById));
    }

    @Transactional(readOnly = true)
    public ServiceDtos.Response get(UUID id) {
        CurrentUser.requireScope(CatalogPermissions.READ);
        return toResponse(find(id));
    }

    @Transactional
    public ServiceDtos.Response create(ServiceDtos.CreateRequest request) {
        ServiceDetails details = new ServiceDetails(
                request.categoryId(),
                request.name().strip(),
                optional(request.description()),
                request.durationMinutes(),
                request.bufferMinutes(),
                ServiceCosts.money(request.price()),
                request.costs() == null ? null : request.costs().normalized(),
                request.resourceTypeIds() == null ? Set.of() : Set.copyOf(request.resourceTypeIds()),
                !Boolean.FALSE.equals(request.onlineBooking()));
        requireFreeName(details.name(), null);
        requireValid(details);
        requireActiveCategory(details.categoryId());
        requireActiveTypes(details.resourceTypeIds());

        OfferedService service = services.saveAndFlush(new OfferedService(details));
        audit.record(new AuditEntry(
                "service.created", ENTITY_TYPE, service.getId(), null, AuditChanges.created(state(service))));
        return toResponse(service);
    }

    @Transactional
    public ServiceDtos.Response update(UUID id, ServiceDtos.UpdateRequest request) {
        OfferedService service = find(id);
        service.requireVersion(request.version());
        Map<String, Object> stateBefore = state(service);
        ServiceDetails before = service.getDetails();
        ServiceDetails after = new ServiceDetails(
                request.categoryId() == null ? before.categoryId() : request.categoryId(),
                request.name() == null ? before.name() : request.name().strip(),
                request.description() == null ? before.description() : optional(request.description()),
                request.durationMinutes() == null ? before.durationMinutes() : request.durationMinutes(),
                request.bufferMinutes() == null ? before.bufferMinutes() : request.bufferMinutes(),
                request.price() == null ? before.price() : ServiceCosts.money(request.price()),
                request.costs() == null ? before.costs() : request.costs().normalized(),
                request.resourceTypeIds() == null
                        ? before.resourceTypeIds()
                        : Set.copyOf(request.resourceTypeIds()),
                request.onlineBooking() == null ? before.onlineBooking() : request.onlineBooking());
        boolean active = request.active() == null ? service.isActive() : request.active();
        boolean reactivated = active && !service.isActive();
        requireFreeName(after.name(), id);
        requireValid(after);
        if (reactivated || !after.categoryId().equals(before.categoryId())) {
            requireActiveCategory(after.categoryId());
        }
        requireActiveTypes(after.resourceTypeIds().stream()
                .filter(type -> reactivated || !before.resourceTypeIds().contains(type))
                .collect(Collectors.toSet()));

        service.update(after);
        service.setActive(active);
        services.flush();
        Map<String, AuditEntry.Change> changes = AuditChanges.between(stateBefore, state(service));
        if (!changes.isEmpty()) {
            audit.record(new AuditEntry("service.updated", ENTITY_TYPE, id, null, changes));
        }
        return toResponse(service);
    }

    private OfferedService find(UUID id) {
        return services.findById(id).orElseThrow(() -> ApiException.notFound("Serviço não encontrado."));
    }

    private void requireFreeName(String name, UUID ownId) {
        services.findByCitextName(name)
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw ApiException.conflict("Já existe um serviço com este nome.");
                });
    }

    private static void requireValid(ServiceDetails details) {
        if (details.costs() != null && !details.costs().hasValidCommission()) {
            throw ApiException.invalid("Informe o tipo e o valor da comissão. A porcentagem vai até 100.");
        }
    }

    private void requireActiveCategory(UUID id) {
        if (categories.findById(id).filter(CatalogLabel::isActive).isEmpty()) {
            throw ApiException.invalid("Escolha uma categoria ativa.");
        }
    }

    private void requireActiveTypes(Set<UUID> ids) {
        long found = types.findAllById(ids).stream().filter(CatalogLabel::isActive).count();
        if (found != ids.size()) {
            throw ApiException.invalid("Escolha tipos de sala ou equipamento ativos.");
        }
    }

    private Map<String, Object> state(OfferedService service) {
        ServiceDetails details = service.getDetails();
        ServiceCosts costs = details.costs();
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", details.name());
        state.put("category", categories.getReferenceById(details.categoryId()).getName());
        state.put("description", details.description());
        state.put("durationMinutes", details.durationMinutes());
        state.put("bufferMinutes", details.bufferMinutes());
        state.put("price", details.price());
        state.put("estimatedCost", costs == null ? null : costs.estimatedCost());
        state.put("commissionType", costs == null ? null : costs.commissionType());
        state.put("commissionValue", costs == null ? null : costs.commissionValue());
        state.put(
                "resourceTypes",
                types.findAllById(details.resourceTypeIds()).stream()
                        .map(CatalogLabel::getName)
                        .sorted()
                        .toList());
        state.put("onlineBooking", details.onlineBooking());
        state.put("active", service.isActive());
        return state;
    }

    private ServiceDtos.Response toResponse(OfferedService service) {
        ServiceDetails details = service.getDetails();
        return toResponse(
                service,
                byId(categories.findAllById(Set.of(details.categoryId()))),
                byId(types.findAllById(details.resourceTypeIds())));
    }

    private static ServiceDtos.Response toResponse(
            OfferedService service, Map<UUID, ServiceCategory> categories, Map<UUID, ResourceType> types) {
        ServiceDetails details = service.getDetails();
        boolean manager = CurrentUser.scopeOf(CatalogPermissions.MANAGE).everywhere();
        return new ServiceDtos.Response(
                service.getId(),
                reference(categories.get(details.categoryId())),
                details.name(),
                details.description(),
                details.durationMinutes(),
                details.bufferMinutes(),
                details.price(),
                manager ? details.costs() : null,
                details.resourceTypeIds().stream()
                        .map(types::get)
                        .map(OfferedServiceService::reference)
                        .sorted(Comparator.comparing(ServiceDtos.LabelReference::name))
                        .toList(),
                details.onlineBooking(),
                service.isActive(),
                service.getVersion());
    }

    private static ServiceDtos.LabelReference reference(CatalogLabel label) {
        return new ServiceDtos.LabelReference(label.getId(), label.getName());
    }

    private static <T extends CatalogLabel> Map<UUID, T> byId(List<T> labels) {
        return labels.stream().collect(Collectors.toMap(CatalogLabel::getId, Function.identity()));
    }

    private static String optional(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
