package com.agendamentoestetica.stock.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.stock.entity.Product;
import com.agendamentoestetica.stock.repository.ProductRepository;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ProductNames implements EntityNames {

    private final ProductRepository repository;

    public ProductNames(ProductRepository repository) {
        this.repository = repository;
    }

    @Override
    public String entityType() {
        return ProductService.ENTITY_TYPE;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return repository.findAllById(ids).stream()
                .collect(Collectors.toMap(Product::getId, Product::getName));
    }
}
