package com.agendamentoestetica.finance.controller;

import com.agendamentoestetica.finance.dto.CashFlowDtos;
import com.agendamentoestetica.finance.dto.IndicatorDtos;
import com.agendamentoestetica.finance.service.CashFlowService;
import com.agendamentoestetica.finance.service.IndicatorService;
import com.agendamentoestetica.finance.service.OpeningBalanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade, então são conferidas nos serviços. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Fluxo de caixa e indicadores")
public class CashFlowController {

    private final CashFlowService cashFlow;
    private final OpeningBalanceService openingBalances;
    private final IndicatorService indicators;

    public CashFlowController(
            CashFlowService cashFlow, OpeningBalanceService openingBalances, IndicatorService indicators) {
        this.cashFlow = cashFlow;
        this.openingBalances = openingBalances;
        this.indicators = indicators;
    }

    @GetMapping("/cash-flow")
    @Operation(
            operationId = "getCashFlow",
            summary = "Ver o que entrou e saiu, e o que ainda deve entrar e sair",
            description = "O período pode ter até um ano e incluir dias futuros")
    public CashFlowDtos.Response get(
            @RequestParam(required = false) UUID unitId, @RequestParam LocalDate from, @RequestParam LocalDate to) {
        return cashFlow.get(unitId, from, to);
    }

    @GetMapping("/cash-flow/opening-balances")
    @Operation(operationId = "listOpeningBalances", summary = "Listar o saldo inicial de cada unidade ativa")
    public List<CashFlowDtos.OpeningBalanceResponse> listOpeningBalances() {
        return openingBalances.list();
    }

    @PutMapping("/cash-flow/opening-balances/{unitId}")
    @Operation(operationId = "changeOpeningBalance", summary = "Informar quanto uma unidade tinha em um dia")
    public CashFlowDtos.OpeningBalanceResponse changeOpeningBalance(
            @PathVariable UUID unitId, @Valid @RequestBody CashFlowDtos.OpeningBalanceRequest request) {
        return openingBalances.change(unitId, request);
    }

    @GetMapping("/indicators")
    @Operation(operationId = "getIndicators", summary = "Ver faturamento, margem e lucro estimado de um mês")
    public IndicatorDtos.Response getIndicators(
            @RequestParam(required = false) UUID unitId,
            @RequestParam
                    @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "deve ser um mês como 2027-01")
                    String month) {
        return indicators.get(unitId, YearMonth.parse(month));
    }
}
