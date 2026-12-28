package com.agendamentoestetica.catalog.controller;

import com.agendamentoestetica.catalog.dto.CatalogLabelDtos;
import com.agendamentoestetica.catalog.service.ResourceTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/resource-types")
@Tag(name = "Tipos de recurso")
public class ResourceTypeController {

    private final ResourceTypeService labels;

    public ResourceTypeController(ResourceTypeService labels) {
        this.labels = labels;
    }

    @GetMapping
    @Operation(operationId = "listResourceTypes", summary = "Listar tipos de sala e equipamento")
    public List<CatalogLabelDtos.Response> list() {
        return labels.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('catalog:manage')")
    @Operation(operationId = "createResourceType", summary = "Criar um tipo de sala ou equipamento")
    public CatalogLabelDtos.Response create(@Valid @RequestBody CatalogLabelDtos.CreateRequest request) {
        return labels.create(request);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('catalog:manage')")
    @Operation(operationId = "updateResourceType", summary = "Renomear, desativar ou reativar um tipo")
    public CatalogLabelDtos.Response update(
            @PathVariable UUID id, @Valid @RequestBody CatalogLabelDtos.UpdateRequest request) {
        return labels.update(id, request);
    }
}
