package com.agendamentoestetica.catalog.controller;

import com.agendamentoestetica.catalog.dto.ServiceDtos;
import com.agendamentoestetica.catalog.service.OfferedServiceService;
import com.agendamentoestetica.catalog.specification.ServiceFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** O catálogo é da empresa inteira, então só quem tem a permissão em todas as unidades pode editá-lo. */
@RestController
@RequestMapping("/api/v1/services")
@Tag(name = "Serviços")
public class ServiceController {

    private final OfferedServiceService services;

    public ServiceController(OfferedServiceService services) {
        this.services = services;
    }

    @GetMapping
    @Operation(operationId = "listServices", summary = "Listar serviços por nome")
    public PageResponse<ServiceDtos.Response> list(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return services.list(new ServiceFilter(search, categoryId, active), page, size);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getService", summary = "Ver um serviço")
    public ServiceDtos.Response get(@PathVariable UUID id) {
        return services.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('catalog:manage')")
    @Operation(operationId = "createService", summary = "Criar um serviço")
    public ServiceDtos.Response create(@Valid @RequestBody ServiceDtos.CreateRequest request) {
        return services.create(request);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('catalog:manage')")
    @Operation(operationId = "updateService", summary = "Editar, desativar ou reativar um serviço")
    public ServiceDtos.Response update(@PathVariable UUID id, @Valid @RequestBody ServiceDtos.UpdateRequest request) {
        return services.update(id, request);
    }
}
