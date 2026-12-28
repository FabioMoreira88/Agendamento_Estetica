package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.finance.dto.SupplierDtos;
import com.agendamentoestetica.finance.entity.Supplier;
import com.agendamentoestetica.finance.repository.SupplierRepository;
import com.agendamentoestetica.finance.specification.SupplierFilter;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Fornecedores da empresa inteira. */
@Service
public class SupplierService {

    static final String ENTITY_TYPE = "supplier";

    private final SupplierRepository suppliers;
    private final AuditTrail audit;

    public SupplierService(SupplierRepository suppliers, AuditTrail audit) {
        this.suppliers = suppliers;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<SupplierDtos.Response> list(SupplierFilter filter, int page, int size) {
        CurrentUser.requireScope(PayableService.MANAGE);
        Page<Supplier> found =
                suppliers.findAll(filter.toSpecification(), PageRequest.of(page, size, Sort.by("name", "id")));
        return PageResponse.of(found, SupplierService::toResponse);
    }

    @Transactional
    public SupplierDtos.Response create(SupplierDtos.CreateRequest request) {
        CurrentUser.requireScope(PayableService.MANAGE);
        String name = request.name().strip();
        requireFreeName(name, null);
        Supplier supplier = new Supplier(name);
        update(supplier, name, request.document(), request.phone(), request.email(), request.notes());
        suppliers.saveAndFlush(supplier);
        record("supplier.created", supplier, Map.of());
        return toResponse(supplier);
    }

    @Transactional
    public SupplierDtos.Response update(UUID id, SupplierDtos.UpdateRequest request) {
        CurrentUser.requireScope(PayableService.MANAGE);
        Supplier supplier =
                suppliers.findById(id).orElseThrow(() -> ApiException.notFound("Fornecedor não encontrado."));
        supplier.requireVersion(request.version());
        String name = request.name().strip();
        requireFreeName(name, id);
        Map<String, Object> before = state(supplier);
        update(supplier, name, request.document(), request.phone(), request.email(), request.notes());
        supplier.setActive(request.active());
        suppliers.flush();
        record("supplier.updated", supplier, before);
        return toResponse(supplier);
    }

    private static void update(
            Supplier supplier, String name, String document, String phone, String email, String notes) {
        supplier.update(
                name,
                PayableService.optional(document),
                PayableService.optional(phone),
                PayableService.optional(email),
                PayableService.optional(notes));
    }

    private void requireFreeName(String name, UUID ownId) {
        suppliers
                .findByCitextName(name)
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw ApiException.conflict("Já existe um fornecedor com este nome.");
                });
    }

    /** O fornecedor pode ser uma pessoa, então a auditoria guarda só os nomes dos campos. */
    private void record(String action, Supplier supplier, Map<String, Object> before) {
        Map<String, AuditEntry.Change> changes =
                AuditChanges.withoutValues(AuditChanges.between(before, state(supplier)));
        if (!changes.isEmpty()) {
            audit.record(new AuditEntry(action, ENTITY_TYPE, supplier.getId(), null, changes));
        }
    }

    private static Map<String, Object> state(Supplier supplier) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", supplier.getName());
        state.put("document", supplier.getDocument());
        state.put("phone", supplier.getPhone());
        state.put("email", supplier.getEmail());
        state.put("notes", supplier.getNotes());
        state.put("active", supplier.isActive());
        return state;
    }

    private static SupplierDtos.Response toResponse(Supplier supplier) {
        return new SupplierDtos.Response(
                supplier.getId(),
                supplier.getName(),
                supplier.getDocument(),
                supplier.getPhone(),
                supplier.getEmail(),
                supplier.getNotes(),
                supplier.isActive(),
                supplier.getVersion());
    }
}
