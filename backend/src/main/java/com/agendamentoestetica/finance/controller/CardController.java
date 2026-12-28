package com.agendamentoestetica.finance.controller;

import com.agendamentoestetica.finance.dto.CardDtos;
import com.agendamentoestetica.finance.enums.CardReceivableStatus;
import com.agendamentoestetica.finance.service.CardReceivableService;
import com.agendamentoestetica.finance.service.CardSettlementService;
import com.agendamentoestetica.finance.service.CardTermsService;
import com.agendamentoestetica.finance.specification.CardReceivableFilter;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade, então são conferidas nos serviços. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Cartão")
public class CardController {

    private final CardTermsService terms;
    private final CardReceivableService receivables;
    private final CardSettlementService settlements;

    public CardController(
            CardTermsService terms, CardReceivableService receivables, CardSettlementService settlements) {
        this.terms = terms;
        this.receivables = receivables;
        this.settlements = settlements;
    }

    @GetMapping("/card-terms/{unitId}")
    @Operation(operationId = "getCardTerms", summary = "Ver as taxas e os prazos da operadora em uma unidade")
    public CardDtos.TermsResponse getTerms(@PathVariable UUID unitId) {
        return terms.get(unitId);
    }

    @PutMapping("/card-terms/{unitId}")
    @Operation(
            operationId = "changeCardTerms",
            summary = "Mudar as taxas e os prazos de uma unidade",
            description = "Vale para as próximas vendas. As parcelas já geradas guardam a taxa do dia da venda")
    public CardDtos.TermsResponse changeTerms(@PathVariable UUID unitId, @Valid @RequestBody CardDtos.TermsRequest request) {
        return terms.change(unitId, request);
    }

    @GetMapping("/card-receivables")
    @Operation(operationId = "listCardReceivables", summary = "Listar as parcelas da operadora, pela previsão")
    public PageResponse<CardDtos.ReceivableResponse> listReceivables(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) CardReceivableStatus status,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return receivables.list(new CardReceivableFilter(unitId, status, from, to), page, size);
    }

    @GetMapping("/card-receivables/summary")
    @Operation(operationId = "getCardReceivablesSummary", summary = "Somar o que a operadora ainda deve depositar")
    public CardDtos.SummaryResponse summarize(@RequestParam(required = false) UUID unitId) {
        return receivables.summarize(unitId);
    }

    @GetMapping("/card-settlements")
    @Operation(operationId = "listCardSettlements", summary = "Listar os depósitos conferidos, dos mais novos aos antigos")
    public PageResponse<CardDtos.SettlementResponse> listSettlements(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return settlements.list(unitId, page, size);
    }

    @PostMapping("/card-settlements")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "settleCardReceivables",
            summary = "Conferir um depósito com o extrato",
            description = "As parcelas precisam ser da mesma unidade")
    public CardDtos.SettlementResponse settle(@Valid @RequestBody CardDtos.SettlementRequest request) {
        return settlements.settle(request);
    }

    @PostMapping("/card-settlements/{id}/reversal")
    @Operation(operationId = "reverseCardSettlement", summary = "Desfazer uma conferência")
    public CardDtos.SettlementResponse reverse(
            @PathVariable UUID id, @Valid @RequestBody CardDtos.ReversalRequest request) {
        return settlements.reverse(id, request);
    }
}
