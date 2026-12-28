package com.agendamentoestetica.stock.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import com.agendamentoestetica.stock.dto.StockDtos;
import com.agendamentoestetica.stock.entity.Product;
import com.agendamentoestetica.stock.entity.StockBalance;
import com.agendamentoestetica.stock.enums.StockAlert;
import com.agendamentoestetica.stock.mapper.StockMapper;
import com.agendamentoestetica.stock.repository.ProductRepository;
import com.agendamentoestetica.stock.repository.StockBalanceRepository;
import com.agendamentoestetica.stock.specification.ProductFilter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saldo dos produtos em uma unidade. */
@Service
public class StockService {

    /** Com quantos dias de antecedência um lote entra no aviso de vencimento. */
    private static final int EXPIRING_DAYS = 30;

    private final ProductRepository products;
    private final StockBalanceRepository balances;
    private final StockBook book;
    private final StockMapper mapper;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public StockService(
            ProductRepository products,
            StockBalanceRepository balances,
            StockBook book,
            StockMapper mapper,
            UnitDirectory units,
            AuditTrail audit) {
        this.products = products;
        this.balances = balances;
        this.book = book;
        this.mapper = mapper;
        this.units = units;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<StockDtos.Response> list(ProductFilter filter, int page, int size) {
        LocalDate today = today(requireUnit(filter.unitId()));
        LocalDate expiringUntil = today.plusDays(EXPIRING_DAYS);
        Page<Product> found = products.findAll(
                filter.toSpecification(expiringUntil), PageRequest.of(page, size, Sort.by("name", "id")));
        Map<UUID, StockDtos.Response> responses =
                mapper.toResponses(filter.unitId(), found.getContent(), today, expiringUntil);
        return PageResponse.of(found, product -> responses.get(product.getId()));
    }

    @Transactional(readOnly = true)
    public StockDtos.Response get(UUID unitId, UUID productId) {
        UnitSummary unit = requireUnit(unitId);
        return respond(
                unit, products.findById(productId).orElseThrow(() -> ApiException.notFound("Produto não encontrado.")));
    }

    @Transactional(readOnly = true)
    public StockDtos.SummaryResponse summarize(UUID unitId) {
        LocalDate expiringUntil = today(requireUnit(unitId)).plusDays(EXPIRING_DAYS);
        Map<StockAlert, Long> alerts = new EnumMap<>(StockAlert.class);
        for (StockAlert alert : StockAlert.values()) {
            alerts.put(
                    alert,
                    products.count(new ProductFilter(null, null, true, unitId, alert).toSpecification(expiringUntil)));
        }
        return new StockDtos.SummaryResponse(
                balances.sumValue(unitId).setScale(2, RoundingMode.HALF_UP),
                alerts.get(StockAlert.NEGATIVE),
                alerts.get(StockAlert.BELOW_MINIMUM),
                alerts.get(StockAlert.EXPIRING));
    }

    @Transactional
    public StockDtos.Response setMinimum(UUID productId, StockDtos.MinimumRequest request) {
        UnitSummary unit = requireUnit(request.unitId());
        StockBalance balance = book.lock(unit.id(), Set.of(productId)).get(productId);
        BigDecimal before = balance.getMinimum();
        balance.setMinimum(request.minimum().setScale(3, RoundingMode.UNNECESSARY));
        balances.flush();
        if (before.compareTo(balance.getMinimum()) != 0) {
            audit.record(new AuditEntry(
                    "product.minimum_changed",
                    ProductService.ENTITY_TYPE,
                    productId,
                    unit.id(),
                    Map.of(
                            "minimum",
                            new AuditEntry.Change(
                                    StockBook.describe(balance.getProduct(), before),
                                    StockBook.describe(balance.getProduct(), balance.getMinimum())))));
        }
        return respond(unit, balance.getProduct());
    }

    private StockDtos.Response respond(UnitSummary unit, Product product) {
        LocalDate today = today(unit);
        return mapper.toResponses(unit.id(), List.of(product), today, today.plusDays(EXPIRING_DAYS))
                .get(product.getId());
    }

    private UnitSummary requireUnit(UUID id) {
        if (!CurrentUser.requireScope(StockPermissions.MANAGE).includes(id)) {
            throw ApiException.notFound("Unidade não encontrada.");
        }
        return units.findByIds(List.of(id)).stream()
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Unidade não encontrada."));
    }

    private static LocalDate today(UnitSummary unit) {
        return LocalDate.now(ZoneId.of(unit.timeZone()));
    }
}
