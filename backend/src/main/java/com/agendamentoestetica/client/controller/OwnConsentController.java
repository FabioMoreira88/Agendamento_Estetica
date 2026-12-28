package com.agendamentoestetica.client.controller;

import com.agendamentoestetica.client.dto.ConsentDtos;
import com.agendamentoestetica.client.service.ConsentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/consents")
@Tag(name = "Área do cliente")
public class OwnConsentController {

    private final ConsentService consents;

    public OwnConsentController(ConsentService consents) {
        this.consents = consents;
    }

    @GetMapping
    @Operation(operationId = "listMyConsents", summary = "Ver os termos atuais e o que o próprio cliente aceitou")
    public List<ConsentDtos.OwnConsentResponse> list() {
        return consents.own();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "acceptTerm", summary = "Aceitar a versão atual de um termo")
    public ConsentDtos.ConsentResponse accept(@Valid @RequestBody ConsentDtos.GrantRequest request) {
        return consents.acceptOwn(request.termId());
    }

    @PostMapping("/{consentId}/revocation")
    @Operation(operationId = "revokeMyConsent", summary = "Retirar um consentimento próprio")
    public ConsentDtos.ConsentResponse revoke(@PathVariable UUID consentId) {
        return consents.revokeOwn(consentId);
    }
}
