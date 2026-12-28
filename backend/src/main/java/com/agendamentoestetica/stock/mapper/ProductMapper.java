package com.agendamentoestetica.stock.mapper;

import com.agendamentoestetica.stock.dto.ProductDtos;
import com.agendamentoestetica.stock.entity.Product;
import com.agendamentoestetica.stock.entity.ProductCategory;

public final class ProductMapper {

    private ProductMapper() {}

    public static ProductDtos.CategoryResponse toCategory(ProductCategory category) {
        return new ProductDtos.CategoryResponse(
                category.getId(), category.getName(), category.isActive(), category.getVersion());
    }

    public static ProductDtos.Response toResponse(Product product) {
        return new ProductDtos.Response(
                product.getId(),
                product.getName(),
                new ProductDtos.CategorySummary(
                        product.getCategory().getId(), product.getCategory().getName()),
                product.getMeasure(),
                product.tracksLots(),
                product.isActive(),
                product.getVersion());
    }
}
