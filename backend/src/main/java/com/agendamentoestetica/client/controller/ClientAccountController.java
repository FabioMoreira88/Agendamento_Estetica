package com.agendamentoestetica.client.controller;

import com.agendamentoestetica.client.dto.ClientAccountDtos;
import com.agendamentoestetica.client.service.ClientAccountsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Clientes")
public class ClientAccountController {

    private final ClientAccountsService accounts;

    public ClientAccountController(ClientAccountsService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/client-accounts/matches")
    @Operation(
            operationId = "listClientAccountMatches",
            summary = "Listar as contas do aplicativo com o telefone de um cadastro que já existia",
            description = "No máximo 100, das mais antigas para as mais novas")
    public List<ClientAccountDtos.MatchResponse> matches() {
        return accounts.matches();
    }

    @GetMapping("/clients/{id}/account")
    @Operation(operationId = "getClientAccount", summary = "Ver se um cliente usa o aplicativo")
    public ClientAccountDtos.StatusResponse status(@PathVariable UUID id) {
        return accounts.status(id);
    }

    @PostMapping("/client-accounts/{accountId}/links")
    @Operation(
            operationId = "linkClientAccount",
            summary = "Ligar uma conta do aplicativo a um cadastro que já existia",
            description = "A pessoa passa a ver o histórico desse cadastro, que recebe o nome, o telefone e o e-mail "
                    + "da conta. Confira antes quem ela é")
    public ClientAccountDtos.StatusResponse link(
            @PathVariable UUID accountId, @Valid @RequestBody ClientAccountDtos.ReviewRequest request) {
        return accounts.link(accountId, request.clientId());
    }

    @DeleteMapping("/client-accounts/{accountId}/links/{clientId}")
    @Operation(operationId = "unlinkClientAccount", summary = "Desligar um cadastro de uma conta do aplicativo")
    public ClientAccountDtos.StatusResponse unlink(@PathVariable UUID accountId, @PathVariable UUID clientId) {
        return accounts.unlink(accountId, clientId);
    }

    @PostMapping("/client-accounts/{accountId}/rejections")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            operationId = "rejectClientAccountMatch",
            summary = "Registrar que a conta e o cadastro são de pessoas diferentes")
    public void reject(@PathVariable UUID accountId, @Valid @RequestBody ClientAccountDtos.ReviewRequest request) {
        accounts.reject(accountId, request.clientId());
    }
}
