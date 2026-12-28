package com.agendamentoestetica.stock.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.stock.entity.ProductCategory;
import com.agendamentoestetica.stock.repository.ProductCategoryRepository;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ProductCategoryNames implements EntityNames {

    private final ProductCategoryRepository repository;

    public ProductCategoryNames(ProductCategoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public String entityType() {
        return ProductCategoryService.ENTITY_TYPE;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return repository.findAllById(ids).stream()
                .collect(Collectors.toMap(ProductCategory::getId, ProductCategory::getName));
    }
}
