package com.agendamentoestetica.finance.controller;

import com.agendamentoestetica.finance.dto.CashDtos;
import com.agendamentoestetica.finance.service.CashService;
import com.agendamentoestetica.finance.specification.CashSessionFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade do caixa, então são conferidas em {@link CashService}. */
@RestController
@RequestMapping("/api/v1/cash-sessions")
@Tag(name = "Caixa")
public class CashController {

    private final CashService cash;

    public CashController(CashService cash) {
        this.cash = cash;
    }

    @GetMapping
    @Operation(operationId = "listCashSessions", summary = "Listar caixas, dos mais novos para os mais antigos")
    public PageResponse<CashDtos.Response> list(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) Boolean open,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return cash.list(new CashSessionFilter(unitId, open, from, to), page, size);
    }

    @GetMapping("/{id}")
    @Operation(
            operationId = "getCashSession",
            summary = "Ver um caixa e suas movimentações",
            description = "Com o caixa aberto, não mostra as vendas nem o valor esperado")
    public CashDtos.DetailsResponse get(@PathVariable UUID id) {
        return cash.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "openCashSession", summary = "Abrir o caixa de uma unidade")
    public CashDtos.DetailsResponse open(@Valid @RequestBody CashDtos.OpenRequest request) {
        return cash.open(request);
    }

    @PostMapping("/{id}/movements")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "registerCashMovement", summary = "Registrar uma sangria ou um suprimento")
    public CashDtos.DetailsResponse move(@PathVariable UUID id, @Valid @RequestBody CashDtos.MovementRequest request) {
        return cash.move(id, request);
    }

    @PostMapping("/{id}/close")
    @Operation(
            operationId = "closeCashSession",
            summary = "Fechar o caixa com o dinheiro contado",
            description = "A resposta mostra o valor esperado e a diferença. A contagem não pode ser refeita")
    public CashDtos.DetailsResponse close(@PathVariable UUID id, @Valid @RequestBody CashDtos.CloseRequest request) {
        return cash.close(id, request);
    }

    @PostMapping("/{id}/justification")
    @Operation(operationId = "justifyCashDifference", summary = "Justificar a diferença de um caixa fechado")
    public CashDtos.DetailsResponse justify(
            @PathVariable UUID id, @Valid @RequestBody CashDtos.JustificationRequest request) {
        return cash.justify(id, request);
    }
}
