package com.agendamentoestetica.packages.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.packages.dto.TemplateDtos;
import com.agendamentoestetica.packages.entity.PackageTemplate;
import com.agendamentoestetica.packages.entity.TemplateItem;
import com.agendamentoestetica.packages.mapper.TemplateMapper;
import com.agendamentoestetica.packages.repository.PackageTemplateRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Modelos de pacote, que valem na empresa inteira. */
@Service
public class TemplateService {

    static final String ENTITY_TYPE = "package_template";

    private final PackageTemplateRepository templates;
    private final TemplateMapper mapper;
    private final ServiceCatalog catalog;
    private final AuditTrail audit;

    public TemplateService(
            PackageTemplateRepository templates, TemplateMapper mapper, ServiceCatalog catalog, AuditTrail audit) {
        this.templates = templates;
        this.mapper = mapper;
        this.catalog = catalog;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<TemplateDtos.Response> list() {
        CurrentUser.requireScope(PackagePermissions.SELL);
        return mapper.toResponses(templates.findAllByOrderByName());
    }

    @Transactional
    public TemplateDtos.Response create(TemplateDtos.CreateRequest request) {
        CurrentUser.requireScope(PackagePermissions.MANAGE);
        String name = request.name().strip();
        requireFreeName(name, null);
        PackageTemplate template = new PackageTemplate();
        template.update(name, request.validityDays(), toItems(request.items(), Set.of()));
        templates.saveAndFlush(template);
        record("package_template.created", template, AuditChanges.created(state(template)));
        return respond(template);
    }

    @Transactional
    public TemplateDtos.Response update(UUID id, TemplateDtos.UpdateRequest request) {
        CurrentUser.requireScope(PackagePermissions.MANAGE);
        PackageTemplate template =
                templates.findById(id).orElseThrow(() -> ApiException.notFound("Pacote não encontrado."));
        template.requireVersion(request.version());
        String name = request.name().strip();
        requireFreeName(name, id);
        Set<UUID> known =
                template.getItems().stream().map(TemplateItem::getServiceId).collect(Collectors.toSet());
        Map<String, Object> before = state(template);
        template.update(name, request.validityDays(), toItems(request.items(), known));
        template.setActive(request.active());
        templates.flush();
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(template));
        if (!changes.isEmpty()) {
            record("package_template.updated", template, changes);
        }
        return respond(template);
    }

    /** @param known serviços que o modelo já tinha, aceitos mesmo desativados */
    private List<TemplateItem> toItems(List<TemplateDtos.ItemRequest> requests, Set<UUID> known) {
        Set<UUID> ids =
                requests.stream().map(TemplateDtos.ItemRequest::serviceId).collect(Collectors.toSet());
        if (ids.size() != requests.size()) {
            throw ApiException.invalid("Inclua cada serviço uma vez só.");
        }
        Set<UUID> allowed = catalog.findByIds(ids).stream()
                .filter(service -> service.active() || known.contains(service.id()))
                .map(ServiceSummary::id)
                .collect(Collectors.toSet());
        if (!allowed.equals(ids)) {
            throw ApiException.invalid("Escolha só serviços ativos.");
        }
        List<TemplateItem> items = new ArrayList<>();
        for (TemplateDtos.ItemRequest item : requests) {
            items.add(new TemplateItem(
                    items.size(),
                    item.serviceId(),
                    item.sessions(),
                    item.price().setScale(2, RoundingMode.UNNECESSARY)));
        }
        return items;
    }

    private void requireFreeName(String name, UUID ownId) {
        templates.findByCitextName(name).filter(other -> !other.getId().equals(ownId)).ifPresent(other -> {
            throw ApiException.conflict("Já existe um pacote com este nome.");
        });
    }

    private TemplateDtos.Response respond(PackageTemplate template) {
        return mapper.toResponses(List.of(template)).getFirst();
    }

    private void record(String action, PackageTemplate template, Map<String, AuditEntry.Change> changes) {
        audit.record(new AuditEntry(action, ENTITY_TYPE, template.getId(), null, changes));
    }

    private Map<String, Object> state(PackageTemplate template) {
        Map<UUID, String> names = catalog
                .findByIds(template.getItems().stream()
                        .map(TemplateItem::getServiceId)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ServiceSummary::id, ServiceSummary::name));
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", template.getName());
        state.put(
                "sessions",
                template.getItems().stream()
                        .map(item -> item.getSessions() + " × " + names.get(item.getServiceId()))
                        .collect(Collectors.joining(", ")));
        state.put("price", template.getPrice());
        state.put("validityDays", template.getValidityDays());
        state.put("active", template.isActive());
        return state;
    }
}
