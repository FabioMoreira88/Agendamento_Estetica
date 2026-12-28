package com.agendamentoestetica.professional.controller;

import com.agendamentoestetica.professional.dto.ProfessionalDtos;
import com.agendamentoestetica.professional.service.ProfessionalAccess;
import com.agendamentoestetica.professional.service.ProfessionalService;
import com.agendamentoestetica.professional.specification.ProfessionalFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade, então são conferidas em {@link ProfessionalAccess}. */
@RestController
@RequestMapping("/api/v1/professionals")
@Tag(name = "Profissionais")
public class ProfessionalController {

    private final ProfessionalService professionals;

    public ProfessionalController(ProfessionalService professionals) {
        this.professionals = professionals;
    }

    @GetMapping
    @Operation(operationId = "listProfessionals", summary = "Listar profissionais por nome")
    public PageResponse<ProfessionalDtos.Response> list(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) UUID serviceId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return professionals.list(new ProfessionalFilter(search, unitId, serviceId, active), page, size);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getProfessional", summary = "Ver um profissional")
    public ProfessionalDtos.Response get(@PathVariable UUID id) {
        return professionals.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createProfessional", summary = "Cadastrar um profissional")
    public ProfessionalDtos.Response create(@Valid @RequestBody ProfessionalDtos.CreateRequest request) {
        return professionals.create(request);
    }

    @PatchMapping("/{id}")
    @Operation(operationId = "updateProfessional", summary = "Editar, desativar ou reativar um profissional")
    public ProfessionalDtos.Response update(
            @PathVariable UUID id, @Valid @RequestBody ProfessionalDtos.UpdateRequest request) {
        return professionals.update(id, request);
    }

    @PutMapping("/{id}/schedule")
    @Operation(operationId = "updateSchedule", summary = "Definir os horários de trabalho em uma unidade")
    public ProfessionalDtos.Response updateSchedule(
            @PathVariable UUID id, @Valid @RequestBody ProfessionalDtos.ScheduleRequest request) {
        return professionals.updateSchedule(id, request);
    }
}
