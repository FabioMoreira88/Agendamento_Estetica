package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.finance.dto.ExpenseCategoryDtos;
import com.agendamentoestetica.finance.entity.ExpenseCategory;
import com.agendamentoestetica.finance.mapper.PayableMapper;
import com.agendamentoestetica.finance.repository.ExpenseCategoryRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Categorias de despesa da empresa inteira. Mudá-las altera os indicadores de todas as unidades. */
@Service
public class ExpenseCategoryService {

    static final String ENTITY_TYPE = "expense_category";

    private final ExpenseCategoryRepository categories;
    private final AuditTrail audit;

    public ExpenseCategoryService(ExpenseCategoryRepository categories, AuditTrail audit) {
        this.categories = categories;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ExpenseCategoryDtos.Response> list() {
        CurrentUser.requireScope(PayableService.MANAGE);
        return categories.findAllByOrderByName().stream()
                .map(PayableMapper::toCategory)
                .toList();
    }

    @Transactional
    public ExpenseCategoryDtos.Response create(ExpenseCategoryDtos.CreateRequest request) {
        requireEverywhere();
        String name = request.name().strip();
        requireFreeName(name, null);
        ExpenseCategory category = categories.saveAndFlush(new ExpenseCategory(name, request.kind()));
        audit.record(new AuditEntry(
                "expense_category.created",
                ENTITY_TYPE,
                category.getId(),
                null,
                AuditChanges.created(state(category))));
        return PayableMapper.toCategory(category);
    }

    @Transactional
    public ExpenseCategoryDtos.Response update(UUID id, ExpenseCategoryDtos.UpdateRequest request) {
        requireEverywhere();
        ExpenseCategory category =
                categories.findById(id).orElseThrow(() -> ApiException.notFound("Categoria não encontrada."));
        category.requireVersion(request.version());
        String name = request.name().strip();
        requireFreeName(name, id);
        Map<String, Object> before = state(category);
        category.update(name, request.kind(), request.active());
        categories.flush();
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(category));
        if (!changes.isEmpty()) {
            audit.record(new AuditEntry("expense_category.updated", ENTITY_TYPE, id, null, changes));
        }
        return PayableMapper.toCategory(category);
    }

    private static void requireEverywhere() {
        if (!CurrentUser.requireScope(PayableService.MANAGE).everywhere()) {
            throw ApiException.forbidden("Só quem gerencia todas as unidades pode mudar as categorias.");
        }
    }

    private void requireFreeName(String name, UUID ownId) {
        categories
                .findByCitextName(name)
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw ApiException.conflict("Já existe uma categoria com este nome.");
                });
    }

    private static Map<String, Object> state(ExpenseCategory category) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", category.getName());
        state.put("expenseKind", category.getKind());
        state.put("active", category.isActive());
        return state;
    }
}
