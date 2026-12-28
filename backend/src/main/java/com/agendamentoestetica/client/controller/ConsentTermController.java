package com.agendamentoestetica.client.controller;

import com.agendamentoestetica.client.dto.ConsentDtos;
import com.agendamentoestetica.client.service.ConsentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/consent-terms")
@Tag(name = "Termos de consentimento")
public class ConsentTermController {

    private final ConsentService consents;

    public ConsentTermController(ConsentService consents) {
        this.consents = consents;
    }

    /** O texto é público por natureza: qualquer pessoa autenticada pode lê-lo antes de aceitar. */
    @GetMapping
    @Operation(operationId = "listConsentTerms", summary = "Ver a versão atual de cada termo")
    public List<ConsentDtos.TermResponse> list() {
        return consents.currentTerms();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('consent-term:manage')")
    @Operation(operationId = "publishConsentTerm", summary = "Publicar uma nova versão de um termo")
    public ConsentDtos.TermResponse publish(@Valid @RequestBody ConsentDtos.PublishTermRequest request) {
        return consents.publish(request);
    }
}
