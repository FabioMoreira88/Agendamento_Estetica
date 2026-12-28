package com.agendamentoestetica.stock.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import com.agendamentoestetica.stock.dto.ProductDtos;
import com.agendamentoestetica.stock.entity.ProductCategory;
import com.agendamentoestetica.stock.mapper.ProductMapper;
import com.agendamentoestetica.stock.repository.ProductCategoryRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Categorias de produto da empresa inteira. */
@Service
public class ProductCategoryService {

    static final String ENTITY_TYPE = "product_category";

    private final ProductCategoryRepository categories;
    private final AuditTrail audit;

    public ProductCategoryService(ProductCategoryRepository categories, AuditTrail audit) {
        this.categories = categories;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ProductDtos.CategoryResponse> list() {
        CurrentUser.requireScope(StockPermissions.MANAGE);
        return categories.findAllByOrderByName().stream()
                .map(ProductMapper::toCategory)
                .toList();
    }

    @Transactional
    public ProductDtos.CategoryResponse create(ProductDtos.CreateCategoryRequest request) {
        CurrentUser.requireScope(StockPermissions.MANAGE);
        String name = request.name().strip();
        requireFreeName(name, null);
        ProductCategory category = categories.saveAndFlush(new ProductCategory(name));
        record("product_category.created", category, AuditChanges.created(state(category)));
        return ProductMapper.toCategory(category);
    }

    @Transactional
    public ProductDtos.CategoryResponse update(UUID id, ProductDtos.UpdateCategoryRequest request) {
        CurrentUser.requireScope(StockPermissions.MANAGE);
        ProductCategory category =
                categories.findById(id).orElseThrow(() -> ApiException.notFound("Categoria não encontrada."));
        category.requireVersion(request.version());
        String name = request.name().strip();
        requireFreeName(name, id);
        Map<String, Object> before = state(category);
        category.update(name, request.active());
        categories.flush();
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(category));
        if (!changes.isEmpty()) {
            record("product_category.updated", category, changes);
        }
        return ProductMapper.toCategory(category);
    }

    private void requireFreeName(String name, UUID ownId) {
        categories
                .findByCitextName(name)
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw ApiException.conflict("Já existe uma categoria com este nome.");
                });
    }

    private void record(String action, ProductCategory category, Map<String, AuditEntry.Change> changes) {
        audit.record(new AuditEntry(action, ENTITY_TYPE, category.getId(), null, changes));
    }

    private static Map<String, Object> state(ProductCategory category) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", category.getName());
        state.put("active", category.isActive());
        return state;
    }
}
