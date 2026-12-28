package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.finance.entity.ExpenseCategory;
import com.agendamentoestetica.finance.repository.ExpenseCategoryRepository;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ExpenseCategoryNames implements EntityNames {

    private final ExpenseCategoryRepository categories;

    public ExpenseCategoryNames(ExpenseCategoryRepository categories) {
        this.categories = categories;
    }

    @Override
    public String entityType() {
        return ExpenseCategoryService.ENTITY_TYPE;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return categories.findAllById(ids).stream()
                .collect(Collectors.toMap(ExpenseCategory::getId, ExpenseCategory::getName));
    }
}
