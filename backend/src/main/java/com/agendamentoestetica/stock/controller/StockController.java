package com.agendamentoestetica.stock.controller;

import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.stock.dto.StockDtos;
import com.agendamentoestetica.stock.dto.StockMovementDtos;
import com.agendamentoestetica.stock.enums.StockAlert;
import com.agendamentoestetica.stock.enums.StockOperationKind;
import com.agendamentoestetica.stock.service.StockMovementService;
import com.agendamentoestetica.stock.service.StockOperationService;
import com.agendamentoestetica.stock.service.StockService;
import com.agendamentoestetica.stock.specification.ProductFilter;
import com.agendamentoestetica.stock.specification.StockMovementFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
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

/** As permissões dependem da unidade, então são conferidas nos serviços. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Estoque")
public class StockController {

    private final StockService stock;
    private final StockMovementService movements;
    private final StockOperationService operations;

    public StockController(
            StockService stock, StockMovementService movements, StockOperationService operations) {
        this.stock = stock;
        this.movements = movements;
        this.operations = operations;
    }

    @GetMapping("/stock")
    @Operation(operationId = "listStock", summary = "Listar o saldo dos produtos ativos em uma unidade, por nome")
    public PageResponse<StockDtos.Response> list(
            @RequestParam UUID unitId,
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) StockAlert alert,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return stock.list(new ProductFilter(search, categoryId, true, unitId, alert), page, size);
    }

    @GetMapping("/stock/summary")
    @Operation(operationId = "getStockSummary", summary = "Ver o valor do estoque e quantos produtos têm avisos")
    public StockDtos.SummaryResponse summarize(@RequestParam UUID unitId) {
        return stock.summarize(unitId);
    }

    @GetMapping("/stock/{productId}")
    @Operation(operationId = "getStockItem", summary = "Ver o saldo e os lotes de um produto em uma unidade")
    public StockDtos.Response get(@PathVariable UUID productId, @RequestParam UUID unitId) {
        return stock.get(unitId, productId);
    }

    @PutMapping("/stock/{productId}/minimum")
    @Operation(operationId = "setStockMinimum", summary = "Definir o estoque mínimo de um produto em uma unidade")
    public StockDtos.Response setMinimum(
            @PathVariable UUID productId, @Valid @RequestBody StockDtos.MinimumRequest request) {
        return stock.setMinimum(productId, request);
    }

    @GetMapping("/stock-movements")
    @Operation(operationId = "listStockMovements", summary = "Listar as movimentações, das mais novas às mais antigas")
    public PageResponse<StockMovementDtos.Response> listMovements(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) UUID productId,
            @RequestParam(required = false) StockOperationKind kind,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return movements.list(new StockMovementFilter(unitId, productId, kind, from, to), page, size);
    }

    @PostMapping("/stock-entries")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "registerStockEntry", summary = "Registrar a entrada de um ou mais produtos")
    public List<StockMovementDtos.Response> enter(@Valid @RequestBody StockMovementDtos.EntryRequest request) {
        return operations.enter(request);
    }

    @PostMapping("/stock-entries/{operationId}/reversal")
    @Operation(
            operationId = "reverseStockEntry",
            summary = "Desfazer uma entrada",
            description = "Só enquanto os produtos dela não tiverem outra movimentação")
    public List<StockMovementDtos.Response> reverse(
            @PathVariable UUID operationId, @Valid @RequestBody StockMovementDtos.ReversalRequest request) {
        return operations.reverse(operationId, request);
    }

    @PostMapping("/stock-exits")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "registerStockExit", summary = "Registrar uso interno, perda ou devolução")
    public List<StockMovementDtos.Response> withdraw(@Valid @RequestBody StockMovementDtos.ExitRequest request) {
        return operations.withdraw(request);
    }

    @PostMapping("/stock-counts")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "registerStockCount",
            summary = "Registrar um inventário",
            description = "O saldo passa a ser o que foi contado, e a diferença fica no histórico")
    public List<StockMovementDtos.Response> count(@Valid @RequestBody StockMovementDtos.CountRequest request) {
        return operations.count(request);
    }
}
