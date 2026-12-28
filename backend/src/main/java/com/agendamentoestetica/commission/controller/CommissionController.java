package com.agendamentoestetica.commission.controller;

import com.agendamentoestetica.commission.dto.CommissionDtos;
import com.agendamentoestetica.commission.enums.CommissionStatus;
import com.agendamentoestetica.commission.service.CommissionPayoutService;
import com.agendamentoestetica.commission.service.CommissionRuleService;
import com.agendamentoestetica.commission.service.CommissionService;
import com.agendamentoestetica.commission.specification.CommissionFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade e do profissional, então são conferidas nos serviços. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Comissões")
public class CommissionController {

    private final CommissionService commissions;
    private final CommissionRuleService rules;
    private final CommissionPayoutService payouts;

    public CommissionController(
            CommissionService commissions, CommissionRuleService rules, CommissionPayoutService payouts) {
        this.commissions = commissions;
        this.rules = rules;
        this.payouts = payouts;
    }

    @GetMapping("/commissions")
    @Operation(
            operationId = "listCommissions",
            summary = "Listar as comissões, dos atendimentos mais novos aos antigos",
            description = "O profissional vê só as suas")
    public PageResponse<CommissionDtos.Response> list(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) UUID professionalId,
            @RequestParam(required = false) CommissionStatus status,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return commissions.list(new CommissionFilter(unitId, professionalId, status, from, to), page, size);
    }

    @GetMapping("/commissions/summary")
    @Operation(
            operationId = "summarizeCommissions",
            summary = "Somar o que está em aberto para cada profissional até um dia de atendimento")
    public List<CommissionDtos.TotalsResponse> summarize(
            @RequestParam(required = false) UUID unitId, @RequestParam LocalDate until) {
        return commissions.summarize(unitId, until);
    }

    @PostMapping("/commissions/rule-application")
    @Operation(
            operationId = "applyCommissionRules",
            summary = "Aplicar as regras atuais às comissões que ficaram sem regra",
            description = "As que já têm regra não mudam")
    public CommissionDtos.ApplyRulesResponse applyRules(@Valid @RequestBody CommissionDtos.ApplyRulesRequest request) {
        return commissions.applyRules(request.unitId());
    }

    @GetMapping("/commission-rules")
    @Operation(operationId = "listCommissionRules", summary = "Listar as regras de comissão")
    public PageResponse<CommissionDtos.RuleResponse> listRules(
            @RequestParam(required = false) UUID professionalId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return rules.list(professionalId, page, size);
    }

    @PostMapping("/commission-rules")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createCommissionRule", summary = "Criar uma regra ou uma campanha")
    public CommissionDtos.RuleResponse createRule(@Valid @RequestBody CommissionDtos.CreateRuleRequest request) {
        return rules.create(request);
    }

    @PutMapping("/commission-rules/{id}")
    @Operation(operationId = "updateCommissionRule", summary = "Mudar o valor de uma regra ou os dados da campanha")
    public CommissionDtos.RuleResponse updateRule(
            @PathVariable UUID id, @Valid @RequestBody CommissionDtos.UpdateRuleRequest request) {
        return rules.update(id, request);
    }

    @DeleteMapping("/commission-rules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            operationId = "deleteCommissionRule",
            summary = "Apagar uma regra",
            description = "As comissões já geradas guardam uma cópia e não mudam")
    public void deleteRule(@PathVariable UUID id) {
        rules.delete(id);
    }

    @GetMapping("/commission-payouts")
    @Operation(
            operationId = "listCommissionPayouts",
            summary = "Listar os pagamentos de comissões, dos mais novos aos antigos",
            description = "O profissional vê só os seus")
    public PageResponse<CommissionDtos.PayoutResponse> listPayouts(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) UUID professionalId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return payouts.list(unitId, professionalId, page, size);
    }

    @GetMapping("/commission-payouts/{id}")
    @Operation(operationId = "getCommissionPayout", summary = "Ver um pagamento e as comissões que entraram nele")
    public CommissionDtos.PayoutDetailsResponse getPayout(@PathVariable UUID id) {
        return payouts.get(id);
    }

    @PostMapping("/commission-payouts")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "payCommissions", summary = "Registrar o pagamento das comissões de um profissional")
    public CommissionDtos.PayoutResponse pay(@Valid @RequestBody CommissionDtos.PayoutRequest request) {
        return payouts.pay(request);
    }

    @PostMapping("/commission-payouts/{id}/reversal")
    @Operation(operationId = "reverseCommissionPayout", summary = "Desfazer um pagamento de comissões")
    public CommissionDtos.PayoutResponse reversePayout(
            @PathVariable UUID id, @Valid @RequestBody CommissionDtos.ReversalRequest request) {
        return payouts.reverse(id, request);
    }
}
