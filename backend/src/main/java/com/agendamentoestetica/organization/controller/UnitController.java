package com.agendamentoestetica.organization.controller;

import com.agendamentoestetica.organization.dto.UnitDtos;
import com.agendamentoestetica.organization.service.UnitService;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

@RestController
@RequestMapping("/api/v1/units")
@PreAuthorize("hasAuthority('unit:manage')")
@Tag(name = "Unidades")
public class UnitController {

    private final UnitService units;

    public UnitController(UnitService units) {
        this.units = units;
    }

    @GetMapping
    @Operation(operationId = "listUnits", summary = "Listar unidades por nome")
    public PageResponse<UnitDtos.Response> list(
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return units.list(active, page, size);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getUnit", summary = "Ver uma unidade")
    public UnitDtos.Response get(@PathVariable UUID id) {
        return units.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createUnit", summary = "Criar uma unidade")
    public UnitDtos.Response create(@Valid @RequestBody UnitDtos.CreateRequest request) {
        return units.create(request);
    }

    @PatchMapping("/{id}")
    @Operation(operationId = "updateUnit", summary = "Editar, desativar ou reativar uma unidade")
    public UnitDtos.Response update(@PathVariable UUID id, @Valid @RequestBody UnitDtos.UpdateRequest request) {
        return units.update(id, request);
    }
}
