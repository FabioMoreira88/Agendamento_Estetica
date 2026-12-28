package com.agendamentoestetica.stock.controller;

import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.stock.dto.ProductDtos;
import com.agendamentoestetica.stock.service.ProductCategoryService;
import com.agendamentoestetica.stock.service.ProductService;
import com.agendamentoestetica.stock.service.ServiceProductService;
import com.agendamentoestetica.stock.specification.ProductFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Estoque")
public class ProductController {

    private final ProductService products;
    private final ProductCategoryService categories;
    private final ServiceProductService serviceProducts;

    public ProductController(
            ProductService products, ProductCategoryService categories, ServiceProductService serviceProducts) {
        this.products = products;
        this.categories = categories;
        this.serviceProducts = serviceProducts;
    }

    @GetMapping("/product-categories")
    @Operation(operationId = "listProductCategories", summary = "Listar as categorias de produto, por nome")
    public List<ProductDtos.CategoryResponse> listCategories() {
        return categories.list();
    }

    @PostMapping("/product-categories")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createProductCategory", summary = "Cadastrar uma categoria de produto")
    public ProductDtos.CategoryResponse createCategory(
            @Valid @RequestBody ProductDtos.CreateCategoryRequest request) {
        return categories.create(request);
    }

    @PutMapping("/product-categories/{id}")
    @Operation(operationId = "updateProductCategory", summary = "Editar ou desativar uma categoria de produto")
    public ProductDtos.CategoryResponse updateCategory(
            @PathVariable UUID id, @Valid @RequestBody ProductDtos.UpdateCategoryRequest request) {
        return categories.update(id, request);
    }

    @GetMapping("/products")
    @Operation(operationId = "listProducts", summary = "Listar os produtos, por nome")
    public PageResponse<ProductDtos.Response> list(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return products.list(new ProductFilter(search, categoryId, active, null, null), page, size);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createProduct", summary = "Cadastrar um produto")
    public ProductDtos.Response create(@Valid @RequestBody ProductDtos.CreateRequest request) {
        return products.create(request);
    }

    @PutMapping("/products/{id}")
    @Operation(operationId = "updateProduct", summary = "Editar ou desativar um produto")
    public ProductDtos.Response update(
            @PathVariable UUID id, @Valid @RequestBody ProductDtos.UpdateRequest request) {
        return products.update(id, request);
    }

    @GetMapping("/services/{id}/products")
    @Operation(operationId = "listServiceProducts", summary = "Listar os produtos que um serviço consome")
    public List<ProductDtos.ServiceProductResponse> listServiceProducts(@PathVariable UUID id) {
        return serviceProducts.list(id);
    }

    @PutMapping("/services/{id}/products")
    @Operation(
            operationId = "replaceServiceProducts",
            summary = "Definir os produtos que um serviço consome",
            description = "Vale para os próximos atendimentos concluídos")
    public List<ProductDtos.ServiceProductResponse> replaceServiceProducts(
            @PathVariable UUID id, @Valid @RequestBody ProductDtos.ServiceProductsRequest request) {
        return serviceProducts.replace(id, request);
    }
}
