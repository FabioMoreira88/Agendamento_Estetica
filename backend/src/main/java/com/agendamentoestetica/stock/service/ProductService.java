package com.agendamentoestetica.stock.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import com.agendamentoestetica.stock.dto.ProductDtos;
import com.agendamentoestetica.stock.entity.Product;
import com.agendamentoestetica.stock.entity.ProductCategory;
import com.agendamentoestetica.stock.mapper.ProductMapper;
import com.agendamentoestetica.stock.repository.ProductCategoryRepository;
import com.agendamentoestetica.stock.repository.ProductRepository;
import com.agendamentoestetica.stock.repository.StockBalanceRepository;
import com.agendamentoestetica.stock.specification.ProductFilter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Produtos da empresa inteira. O saldo é de cada unidade. */
@Service
public class ProductService {

    static final String ENTITY_TYPE = "product";

    private final ProductRepository products;
    private final ProductCategoryRepository categories;
    private final StockBalanceRepository balances;
    private final AuditTrail audit;

    public ProductService(
            ProductRepository products,
            ProductCategoryRepository categories,
            StockBalanceRepository balances,
            AuditTrail audit) {
        this.products = products;
        this.categories = categories;
        this.balances = balances;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductDtos.Response> list(ProductFilter filter, int page, int size) {
        CurrentUser.requireScope(StockPermissions.MANAGE);
        Page<Product> found =
                products.findAll(filter.toSpecification(null), PageRequest.of(page, size, Sort.by("name", "id")));
        return PageResponse.of(found, ProductMapper::toResponse);
    }

    @Transactional
    public ProductDtos.Response create(ProductDtos.CreateRequest request) {
        CurrentUser.requireScope(StockPermissions.MANAGE);
        String name = request.name().strip();
        requireFreeName(name, null);
        Product product = products.saveAndFlush(new Product(
                name, requireCategory(request.categoryId(), null), request.measure(), request.tracksLots()));
        record("product.created", product, AuditChanges.created(state(product)));
        return ProductMapper.toResponse(product);
    }

    @Transactional
    public ProductDtos.Response update(UUID id, ProductDtos.UpdateRequest request) {
        CurrentUser.requireScope(StockPermissions.MANAGE);
        Product product =
                products.findForChange(id).orElseThrow(() -> ApiException.notFound("Produto não encontrado."));
        product.requireVersion(request.version());
        String name = request.name().strip();
        requireFreeName(name, id);
        if (request.measure() != product.getMeasure() && balances.hasMovements(id)) {
            throw ApiException.conflict("A medida não muda depois da primeira movimentação. Cadastre outro produto.");
        }
        if (product.isActive() && !request.active() && balances.hasStock(id)) {
            throw ApiException.conflict("Este produto ainda tem saldo em uma unidade. Zere antes de desativar.");
        }
        Map<String, Object> before = state(product);
        product.update(
                name,
                requireCategory(request.categoryId(), product.getCategory()),
                request.measure(),
                request.tracksLots());
        product.setActive(request.active());
        products.flush();
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(product));
        if (!changes.isEmpty()) {
            record("product.updated", product, changes);
        }
        return ProductMapper.toResponse(product);
    }

    /** @param current aceita mesmo desativada, porque o produto já estava nela */
    private ProductCategory requireCategory(UUID id, ProductCategory current) {
        if (current != null && current.getId().equals(id)) {
            return current;
        }
        return categories
                .findById(id)
                .filter(ProductCategory::isActive)
                .orElseThrow(() -> ApiException.invalid("Escolha uma categoria ativa."));
    }

    private void requireFreeName(String name, UUID ownId) {
        products.findByCitextName(name).filter(other -> !other.getId().equals(ownId)).ifPresent(other -> {
            throw ApiException.conflict("Já existe um produto com este nome.");
        });
    }

    private void record(String action, Product product, Map<String, AuditEntry.Change> changes) {
        audit.record(new AuditEntry(action, ENTITY_TYPE, product.getId(), null, changes));
    }

    private static Map<String, Object> state(Product product) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", product.getName());
        state.put("category", product.getCategory().getName());
        state.put("measure", product.getMeasure());
        state.put("tracksLots", product.tracksLots());
        state.put("active", product.isActive());
        return state;
    }
}
