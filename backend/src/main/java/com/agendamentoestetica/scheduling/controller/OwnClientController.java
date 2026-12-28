package com.agendamentoestetica.scheduling.controller;

import com.agendamentoestetica.scheduling.dto.OwnClientDtos;
import com.agendamentoestetica.scheduling.service.OwnClientService;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/clients")
@Tag(name = "Área do profissional")
public class OwnClientController {

    private final OwnClientService clients;

    public OwnClientController(OwnClientService clients) {
        this.clients = clients;
    }

    @GetMapping
    @Operation(operationId = "listMyClients", summary = "Listar os clientes que você atende, por nome")
    public PageResponse<OwnClientDtos.Response> list(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return clients.list(search, page, size);
    }
}
