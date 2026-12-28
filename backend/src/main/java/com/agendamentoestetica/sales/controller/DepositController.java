package com.agendamentoestetica.sales.controller;

import com.agendamentoestetica.sales.dto.DepositDtos;
import com.agendamentoestetica.sales.service.ClientCreditService;
import com.agendamentoestetica.sales.service.DepositPolicyService;
import com.agendamentoestetica.sales.service.DepositService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@Tag(name = "Sinal e crédito do cliente")
public class DepositController {

    private final DepositService deposits;
    private final DepositPolicyService policies;
    private final ClientCreditService credits;

    public DepositController(DepositService deposits, DepositPolicyService policies, ClientCreditService credits) {
        this.deposits = deposits;
        this.policies = policies;
        this.credits = credits;
    }

    @GetMapping("/deposits")
    @Operation(operationId = "listDeposits", summary = "Ver os sinais de um agendamento")
    public List<DepositDtos.Response> list(@RequestParam UUID appointmentId) {
        return deposits.list(appointmentId);
    }

    @PostMapping("/deposits")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "registerDeposit",
            summary = "Registrar o sinal de um agendamento",
            description = "Na chegada do cliente, o sinal entra na conta sozinho. Devolve todos os sinais do agendamento")
    public List<DepositDtos.Response> register(@Valid @RequestBody DepositDtos.RegisterRequest request) {
        return deposits.register(request);
    }

    @PostMapping("/deposits/{id}/credit")
    @Operation(
            operationId = "creditDeposit",
            summary = "Transformar em crédito um sinal guardado ou retido",
            description = "Exceção da gerência, que vale fora do prazo de cancelamento")
    public List<DepositDtos.Response> credit(
            @PathVariable UUID id, @Valid @RequestBody DepositDtos.CreditRequest request) {
        return deposits.credit(id, request);
    }

    @GetMapping("/deposit-policies")
    @Operation(operationId = "listDepositPolicies", summary = "Ver a regra de cancelamento de cada unidade")
    public List<DepositDtos.PolicyResponse> listPolicies() {
        return policies.list();
    }

    @PutMapping("/deposit-policies/{unitId}")
    @Operation(
            operationId = "changeDepositPolicy",
            summary = "Mudar a regra de cancelamento de uma unidade",
            description = "Vale para os próximos sinais. Os já recebidos seguem a regra de quando foram pagos")
    public DepositDtos.PolicyResponse changePolicy(
            @PathVariable UUID unitId, @Valid @RequestBody DepositDtos.PolicyRequest request) {
        return policies.change(unitId, request);
    }

    @GetMapping("/clients/{clientId}/credit")
    @Operation(operationId = "getClientCredit", summary = "Ver o saldo e o extrato do crédito de um cliente")
    public DepositDtos.CreditResponse getCredit(@PathVariable UUID clientId) {
        return credits.get(clientId);
    }

    @PostMapping("/clients/{clientId}/credit/payouts")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "payOutClientCredit",
            summary = "Devolver o crédito ao cliente em dinheiro",
            description = "Só registra a devolução. O dinheiro é devolvido por quem atende")
    public DepositDtos.CreditResponse payOut(
            @PathVariable UUID clientId, @Valid @RequestBody DepositDtos.PayoutRequest request) {
        return credits.payOut(clientId, request);
    }
}
