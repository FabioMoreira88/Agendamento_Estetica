package com.agendamentoestetica.stock.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import com.agendamentoestetica.stock.dto.ProductDtos;
import com.agendamentoestetica.stock.entity.Product;
import com.agendamentoestetica.stock.entity.ServiceProduct;
import com.agendamentoestetica.stock.mapper.ProductMapper;
import com.agendamentoestetica.stock.repository.ProductRepository;
import com.agendamentoestetica.stock.repository.ServiceProductRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** O que cada serviço consome. Vale na empresa inteira, como o preço dos serviços. */
@Service
public class ServiceProductService {

    private final ServiceProductRepository consumption;
    private final ProductRepository products;
    private final ServiceCatalog catalog;
    private final AuditTrail audit;

    public ServiceProductService(
            ServiceProductRepository consumption,
            ProductRepository products,
            ServiceCatalog catalog,
            AuditTrail audit) {
        this.consumption = consumption;
        this.products = products;
        this.catalog = catalog;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ProductDtos.ServiceProductResponse> list(UUID serviceId) {
        CurrentUser.requireScope(StockPermissions.MANAGE);
        requireService(serviceId);
        return toResponses(consumption.findByServices(List.of(serviceId)));
    }

    /** Vale para os próximos atendimentos concluídos. */
    @Transactional
    public List<ProductDtos.ServiceProductResponse> replace(
            UUID serviceId, ProductDtos.ServiceProductsRequest request) {
        if (!CurrentUser.requireScope(StockPermissions.MANAGE).everywhere()) {
            throw ApiException.forbidden("Só quem controla o estoque de todas as unidades pode mudar isto.");
        }
        requireService(serviceId);
        List<ServiceProduct> current = consumption.findByServices(List.of(serviceId));
        String before = describe(current);
        Map<UUID, ServiceProduct> known = current.stream()
                .collect(Collectors.toMap(item -> item.getProduct().getId(), Function.identity()));
        Map<UUID, BigDecimal> wanted = new HashMap<>();
        for (ProductDtos.ServiceProductRequest item : request.items()) {
            if (wanted.put(item.productId(), item.quantity().setScale(3, RoundingMode.UNNECESSARY)) != null) {
                throw ApiException.invalid("Inclua cada produto uma vez só.");
            }
        }
        Map<UUID, Product> found = products.findForUse(wanted.keySet()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        wanted.forEach((productId, quantity) -> {
            ServiceProduct item = known.remove(productId);
            Product product = found.get(productId);
            if (item != null) {
                item.setQuantity(quantity);
            } else if (product != null && product.isActive()) {
                consumption.save(new ServiceProduct(serviceId, product, quantity));
            } else {
                throw ApiException.invalid("Escolha só produtos ativos.");
            }
        });
        consumption.deleteAll(known.values());
        consumption.flush();
        List<ServiceProduct> saved = consumption.findByServices(List.of(serviceId));
        String after = describe(saved);
        if (!after.equals(before)) {
            audit.record(new AuditEntry(
                    "service.products_changed",
                    "service",
                    serviceId,
                    null,
                    Map.of("products", new AuditEntry.Change(before, after))));
        }
        return toResponses(saved);
    }

    private void requireService(UUID id) {
        if (catalog.findByIds(List.of(id)).isEmpty()) {
            throw ApiException.notFound("Serviço não encontrado.");
        }
    }

    private static List<ProductDtos.ServiceProductResponse> toResponses(List<ServiceProduct> items) {
        return items.stream()
                .map(item -> new ProductDtos.ServiceProductResponse(
                        ProductMapper.toResponse(item.getProduct()), item.getQuantity()))
                .toList();
    }

    private static String describe(List<ServiceProduct> items) {
        return items.stream()
                .map(item -> StockBook.describe(item.getProduct(), item.getQuantity()))
                .collect(Collectors.joining(", "));
    }
}
