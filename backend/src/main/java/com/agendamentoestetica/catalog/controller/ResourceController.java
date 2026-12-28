package com.agendamentoestetica.catalog.controller;

import com.agendamentoestetica.catalog.dto.ResourceDtos;
import com.agendamentoestetica.catalog.service.ResourceService;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

/** As permissões dependem da unidade, então são conferidas em {@link ResourceService}. */
@RestController
@RequestMapping("/api/v1/resources")
@Tag(name = "Salas e equipamentos")
public class ResourceController {

    private final ResourceService resources;

    public ResourceController(ResourceService resources) {
        this.resources = resources;
    }

    @GetMapping
    @Operation(operationId = "listResources", summary = "Listar salas e equipamentos por nome")
    public PageResponse<ResourceDtos.Response> list(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return resources.list(unitId, active, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createResource", summary = "Criar uma sala ou equipamento")
    public ResourceDtos.Response create(@Valid @RequestBody ResourceDtos.CreateRequest request) {
        return resources.create(request);
    }

    @PatchMapping("/{id}")
    @Operation(operationId = "updateResource", summary = "Renomear, desativar ou reativar uma sala ou equipamento")
    public ResourceDtos.Response update(@PathVariable UUID id, @Valid @RequestBody ResourceDtos.UpdateRequest request) {
        return resources.update(id, request);
    }
}
