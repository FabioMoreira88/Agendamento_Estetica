package com.agendamentoestetica.client.internal;

import com.agendamentoestetica.shared.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** As permissões são conferidas nos serviços, porque valem em qualquer unidade. */
@RestController
@RequestMapping("/api/v1/clients")
@Tag(name = "Clientes")
class ClientController {

    private final ClientService clients;
    private final ConsentService consents;

    ClientController(ClientService clients, ConsentService consents) {
        this.clients = clients;
        this.consents = consents;
    }

    @GetMapping
    @Operation(
            operationId = "listClients",
            summary = "Listar clientes por nome",
            description = "A busca aceita nome, e-mail, telefone ou CPF")
    PageResponse<ClientDtos.Summary> list(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return clients.list(new ClientFilter(search, active), page, size);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getClient", summary = "Ver um cliente")
    ClientDtos.Response get(@PathVariable UUID id) {
        return clients.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createClient", summary = "Cadastrar um cliente")
    ClientDtos.Response create(@Valid @RequestBody ClientDtos.CreateRequest request) {
        return clients.create(request);
    }

    @PatchMapping("/{id}")
    @Operation(operationId = "updateClient", summary = "Editar, desativar ou reativar um cliente")
    ClientDtos.Response update(@PathVariable UUID id, @Valid @RequestBody ClientDtos.UpdateRequest request) {
        return clients.update(id, request);
    }

    @GetMapping("/{id}/consents")
    @Operation(operationId = "listConsents", summary = "Ver o histórico de consentimentos de um cliente")
    List<ConsentDtos.ConsentResponse> listConsents(@PathVariable UUID id) {
        return consents.list(id);
    }

    @PostMapping("/{id}/consents")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "grantConsent",
            summary = "Registrar que o cliente aceitou a versão atual de um termo",
            description = "Substitui o consentimento dado a uma versão anterior")
    ConsentDtos.ConsentResponse grantConsent(
            @PathVariable UUID id, @Valid @RequestBody ConsentDtos.GrantRequest request) {
        return consents.grant(id, request.termId());
    }

    @PostMapping("/{id}/consents/{consentId}/revocation")
    @Operation(operationId = "revokeConsent", summary = "Registrar que o cliente retirou um consentimento")
    ConsentDtos.ConsentResponse revokeConsent(@PathVariable UUID id, @PathVariable UUID consentId) {
        return consents.revoke(id, consentId);
    }
}
