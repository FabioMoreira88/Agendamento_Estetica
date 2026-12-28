package com.agendamentoestetica.catalog.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.dto.CatalogLabelDtos;
import com.agendamentoestetica.catalog.entity.CatalogLabel;
import com.agendamentoestetica.catalog.repository.CatalogLabelRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/** Cadastro comum às classificações do catálogo. */
@Transactional
public abstract class CatalogLabelService<T extends CatalogLabel> {

    private final CatalogLabelRepository<T> labels;
    private final AuditTrail audit;

    protected CatalogLabelService(CatalogLabelRepository<T> labels, AuditTrail audit) {
        this.labels = labels;
        this.audit = audit;
    }

    protected abstract String entityType();

    protected abstract T newLabel(String name);

    /** Recusa a desativação enquanto algo ativo depender da classificação. */
    protected abstract void requireUnused(UUID id);

    @Transactional(readOnly = true)
    public List<CatalogLabelDtos.Response> list() {
        CurrentUser.requireScope(CatalogPermissions.READ);
        return labels.findAllByOrderByName().stream()
                .map(CatalogLabelService::toResponse)
                .toList();
    }

    public CatalogLabelDtos.Response create(CatalogLabelDtos.CreateRequest request) {
        String name = request.name().strip();
        requireFreeName(name, null);
        T label = labels.saveAndFlush(newLabel(name));
        audit.record(new AuditEntry(
                entityType() + ".created", entityType(), label.getId(), null, AuditChanges.created(state(label))));
        return toResponse(label);
    }

    public CatalogLabelDtos.Response update(UUID id, CatalogLabelDtos.UpdateRequest request) {
        T label = labels.findById(id).orElseThrow(() -> ApiException.notFound("Registro não encontrado."));
        label.requireVersion(request.version());
        Map<String, Object> before = state(label);
        String name = request.name() == null ? label.getName() : request.name().strip();
        requireFreeName(name, id);
        boolean active = request.active() == null ? label.isActive() : request.active();
        if (label.isActive() && !active) {
            requireUnused(id);
        }
        label.update(name, active);
        labels.flush();
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(label));
        if (!changes.isEmpty()) {
            audit.record(new AuditEntry(entityType() + ".updated", entityType(), id, null, changes));
        }
        return toResponse(label);
    }

    private void requireFreeName(String name, UUID ownId) {
        labels.findByCitextName(name)
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw ApiException.conflict("Já existe um registro com este nome.");
                });
    }

    private static Map<String, Object> state(CatalogLabel label) {
        return Map.of("name", label.getName(), "active", label.isActive());
    }

    private static CatalogLabelDtos.Response toResponse(CatalogLabel label) {
        return new CatalogLabelDtos.Response(label.getId(), label.getName(), label.isActive(), label.getVersion());
    }
}
