package com.agendamentoestetica.stock.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.finance.SupplierDirectory;
import com.agendamentoestetica.finance.SupplierSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import com.agendamentoestetica.stock.dto.StockMovementDtos;
import com.agendamentoestetica.stock.entity.Product;
import com.agendamentoestetica.stock.entity.StockBalance;
import com.agendamentoestetica.stock.entity.StockLot;
import com.agendamentoestetica.stock.entity.StockMovement;
import com.agendamentoestetica.stock.entity.StockOperation;
import com.agendamentoestetica.stock.enums.StockOperationKind;
import com.agendamentoestetica.stock.mapper.StockMovementMapper;
import com.agendamentoestetica.stock.repository.StockMovementRepository;
import com.agendamentoestetica.stock.repository.StockOperationRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Entradas, saídas e contagens registradas por uma pessoa. */
@Service
public class StockOperationService {

    static final String ENTITY_TYPE = "stock_operation";

    private static final Set<StockOperationKind> EXITS =
            EnumSet.of(StockOperationKind.INTERNAL_USE, StockOperationKind.LOSS, StockOperationKind.RETURN);

    private final StockOperationRepository operations;
    private final StockMovementRepository movements;
    private final StockBook book;
    private final StockMovementMapper mapper;
    private final SupplierDirectory suppliers;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public StockOperationService(
            StockOperationRepository operations,
            StockMovementRepository movements,
            StockBook book,
            StockMovementMapper mapper,
            SupplierDirectory suppliers,
            UnitDirectory units,
            AuditTrail audit) {
        this.operations = operations;
        this.movements = movements;
        this.book = book;
        this.mapper = mapper;
        this.suppliers = suppliers;
        this.units = units;
        this.audit = audit;
    }

    @Transactional
    public List<StockMovementDtos.Response> enter(StockMovementDtos.EntryRequest request) {
        LocalDate today = today(request.unitId());
        StockOperation previous =
                findPrevious(request.requestId(), StockOperationKind.ENTRY, request.unitId());
        if (previous != null) {
            return respond(previous);
        }
        if (request.supplierId() != null
                && suppliers.findByIds(List.of(request.supplierId())).stream().noneMatch(SupplierSummary::active)) {
            throw ApiException.invalid("Escolha um fornecedor ativo.");
        }
        Map<UUID, StockBalance> balances = book.lock(
                request.unitId(),
                request.items().stream()
                        .map(StockMovementDtos.EntryItemRequest::productId)
                        .collect(Collectors.toSet()));
        StockOperation operation = save(StockOperation.entry(
                request.unitId(),
                request.requestId(),
                today,
                request.supplierId(),
                optional(request.document()),
                CurrentUser.id().orElseThrow()));
        for (StockMovementDtos.EntryItemRequest item : request.items()) {
            movements.saveAndFlush(receive(operation, balances.get(item.productId()), item, today));
        }
        return finish("stock.entered", operation);
    }

    private StockMovement receive(
            StockOperation operation,
            StockBalance balance,
            StockMovementDtos.EntryItemRequest item,
            LocalDate today) {
        Product product = balance.getProduct();
        BigDecimal quantity = scale(item.quantity());
        BigDecimal cost = item.cost().setScale(2, RoundingMode.UNNECESSARY);
        String code = optional(item.lotCode());
        if (item.expiresOn() == null) {
            if (product.tracksLots() || code != null) {
                throw ApiException.invalid("Informe a validade de " + product.getName() + ".");
            }
            return balance.receive(operation, null, quantity, BigDecimal.ZERO, cost);
        }
        if (item.expiresOn().isBefore(today)) {
            throw ApiException.invalid("A validade de " + product.getName() + " já passou.");
        }
        // O que já foi usado sem saldo saiu desta entrada, então não chega ao lote.
        BigDecimal missing = StockBook.withoutLot(balance, book.findLots(balance))
                .negate()
                .max(BigDecimal.ZERO);
        BigDecimal stored = quantity.subtract(missing).max(BigDecimal.ZERO);
        return balance.receive(
                operation, book.findOrCreateLot(balance, code, item.expiresOn()), quantity, stored, cost);
    }

    @Transactional
    public List<StockMovementDtos.Response> withdraw(StockMovementDtos.ExitRequest request) {
        LocalDate today = today(request.unitId());
        if (!EXITS.contains(request.kind())) {
            throw ApiException.invalid("Escolha uso interno, perda ou devolução.");
        }
        StockOperation previous = findPrevious(request.requestId(), request.kind(), request.unitId());
        if (previous != null) {
            return respond(previous);
        }
        StockBalance balance =
                book.lock(request.unitId(), Set.of(request.productId())).get(request.productId());
        List<StockLot> held = book.findLots(balance);
        StockLot lot = request.lotId() == null ? null : requireLot(held, request.lotId());
        BigDecimal quantity = scale(request.quantity());
        BigDecimal available = lot == null ? StockBook.withoutLot(balance, held) : lot.getQuantity();
        if (quantity.compareTo(available) > 0) {
            throw ApiException.conflict(
                    lot == null && !held.isEmpty()
                            ? "Escolha de qual lote o produto saiu."
                            : "Só há %s."
                                    .formatted(StockBook.describe(
                                            balance.getProduct(), available.max(BigDecimal.ZERO))));
        }
        StockOperation operation = save(StockOperation.manual(
                request.kind(),
                request.unitId(),
                request.requestId(),
                today,
                request.reason().strip(),
                CurrentUser.id().orElseThrow()));
        movements.saveAndFlush(balance.change(operation, lot, null, quantity.negate()));
        return finish("stock.withdrawn", operation);
    }

    /** Grava também o que não teve diferença, para mostrar que foi conferido. */
    @Transactional
    public List<StockMovementDtos.Response> count(StockMovementDtos.CountRequest request) {
        LocalDate today = today(request.unitId());
        StockOperation previous =
                findPrevious(request.requestId(), StockOperationKind.COUNT, request.unitId());
        if (previous != null) {
            return respond(previous);
        }
        if (request.items().stream()
                        .map(item -> Arrays.asList(item.productId(), item.lotId()))
                        .distinct()
                        .count()
                != request.items().size()) {
            throw ApiException.invalid("Conte cada produto ou lote uma vez só.");
        }
        Map<UUID, StockBalance> balances = book.lock(
                request.unitId(),
                request.items().stream()
                        .map(StockMovementDtos.CountItemRequest::productId)
                        .collect(Collectors.toSet()));
        StockOperation operation = save(StockOperation.manual(
                StockOperationKind.COUNT,
                request.unitId(),
                request.requestId(),
                today,
                request.reason().strip(),
                CurrentUser.id().orElseThrow()));
        for (StockMovementDtos.CountItemRequest item : request.items()) {
            StockBalance balance = balances.get(item.productId());
            List<StockLot> held = book.findLots(balance);
            StockLot lot = item.lotId() == null ? null : requireLot(held, item.lotId());
            BigDecimal recorded = lot == null ? StockBook.withoutLot(balance, held) : lot.getQuantity();
            if (recorded.compareTo(item.expected()) != 0) {
                throw ApiException.conflict("O saldo de %s mudou durante a contagem. Atualize a página e confira."
                        .formatted(balance.getProduct().getName()));
            }
            movements.saveAndFlush(
                    balance.change(operation, lot, null, scale(item.counted()).subtract(recorded)));
        }
        return finish("stock.counted", operation);
    }

    /** Só enquanto nada mais aconteceu com os produtos, porque depois o custo médio já foi usado. */
    @Transactional
    public List<StockMovementDtos.Response> reverse(UUID id, StockMovementDtos.ReversalRequest request) {
        UnitScope scope = CurrentUser.requireScope(StockPermissions.MANAGE);
        StockOperation entry = operations
                .findById(id)
                .filter(found -> scope.includes(found.getUnitId()) && found.getKind() == StockOperationKind.ENTRY)
                .orElseThrow(() -> ApiException.notFound("Entrada não encontrada."));
        LocalDate today = today(entry.getUnitId());
        List<StockMovement> received = movements.findByOperation(id);
        Set<UUID> productIds = received.stream()
                .map(movement -> movement.getBalance().getProduct().getId())
                .collect(Collectors.toSet());
        Map<UUID, StockBalance> balances = book.lock(entry.getUnitId(), productIds);
        if (operations.findReversible(Set.of(id)).isEmpty()) {
            throw ApiException.conflict("Os produtos já tiveram outra movimentação. Corrija o saldo com uma contagem.");
        }
        StockOperation operation = save(StockOperation.reversalOf(
                entry, today, request.reason().strip(), CurrentUser.id().orElseThrow()));
        for (StockMovement movement : received.reversed()) {
            StockBalance balance = balances.get(movement.getBalance().getProduct().getId());
            StockMovement before = movements
                    .findByNumber(balance.getId(), movement.getNumber() - 1)
                    .orElse(null);
            movements.saveAndFlush(balance.undo(operation, movement, before));
        }
        return finish("stock.reversed", operation);
    }

    /** O pedido repetido devolve o que já foi registrado. */
    private StockOperation findPrevious(UUID requestId, StockOperationKind kind, UUID unitId) {
        StockOperation previous = operations.findByRequestId(requestId).orElse(null);
        if (previous != null && (previous.getKind() != kind || !previous.getUnitId().equals(unitId))) {
            throw reusedRequest();
        }
        return previous;
    }

    private StockOperation save(StockOperation operation) {
        try {
            return operations.saveAndFlush(operation);
        } catch (DataIntegrityViolationException ex) {
            // O mesmo código chegou ao mesmo tempo em outro pedido.
            throw reusedRequest();
        }
    }

    private List<StockMovementDtos.Response> finish(String action, StockOperation operation) {
        List<StockMovement> recorded = movements.findByOperation(operation.getId());
        Map<String, Object> values = new LinkedHashMap<>();
        values.put(
                "products",
                recorded.stream()
                        .map(movement -> StockBook.describe(
                                movement.getBalance().getProduct(), movement.getQuantity()))
                        .collect(Collectors.joining(", ")));
        values.put("cost", recorded.stream().map(StockMovement::getCost).reduce(BigDecimal.ZERO, BigDecimal::add));
        if (operation.getReason() != null) {
            values.put("reason", operation.getReason());
        }
        audit.record(new AuditEntry(
                action, ENTITY_TYPE, operation.getId(), operation.getUnitId(), AuditChanges.created(values)));
        return mapper.toResponses(recorded);
    }

    private List<StockMovementDtos.Response> respond(StockOperation operation) {
        return mapper.toResponses(movements.findByOperation(operation.getId()));
    }

    /** Também confere a permissão na unidade. */
    private LocalDate today(UUID unitId) {
        UnitScope scope = CurrentUser.requireScope(StockPermissions.MANAGE);
        return units.findActive().stream()
                .filter(unit -> unit.id().equals(unitId) && scope.includes(unitId))
                .findFirst()
                .map(unit -> LocalDate.now(ZoneId.of(unit.timeZone())))
                .orElseThrow(() -> ApiException.notFound("Unidade não encontrada."));
    }

    private static StockLot requireLot(List<StockLot> held, UUID id) {
        return held.stream()
                .filter(lot -> lot.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> ApiException.conflict("Este lote não tem mais saldo. Atualize a página."));
    }

    private static BigDecimal scale(BigDecimal quantity) {
        return quantity.setScale(3, RoundingMode.UNNECESSARY);
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static ApiException reusedRequest() {
        return ApiException.conflict("Este pedido já foi usado em outra movimentação.");
    }
}
