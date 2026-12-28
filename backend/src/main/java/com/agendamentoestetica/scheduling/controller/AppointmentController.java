package com.agendamentoestetica.scheduling.controller;

import com.agendamentoestetica.scheduling.dto.AppointmentDtos;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.scheduling.service.AppointmentAccess;
import com.agendamentoestetica.scheduling.service.AppointmentService;
import com.agendamentoestetica.scheduling.service.AvailabilityService;
import com.agendamentoestetica.scheduling.specification.AppointmentFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.List;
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

/** As permissões dependem da unidade e do profissional, então são conferidas em {@link AppointmentAccess}. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Agenda")
public class AppointmentController {

    private final AppointmentService appointments;
    private final AvailabilityService availability;

    public AppointmentController(AppointmentService appointments, AvailabilityService availability) {
        this.appointments = appointments;
        this.availability = availability;
    }

    @PostMapping("/availability")
    @Operation(
            operationId = "searchAvailability",
            summary = "Consultar horários livres em um dia",
            description = "Só consulta. Usa POST porque recebe a lista de serviços na ordem.")
    public List<AppointmentDtos.Slot> searchAvailability(
            @Valid @RequestBody AppointmentDtos.AvailabilityRequest request) {
        return availability.search(request);
    }

    @GetMapping("/appointments")
    @Operation(operationId = "listAppointments", summary = "Listar agendamentos pelo início")
    public PageResponse<AppointmentDtos.Response> list(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) UUID professionalId,
            @RequestParam(required = false) UUID clientId,
            @RequestParam(required = false) AppointmentStatus status,
            @Parameter(description = "Verdadeiro só para os pedidos do aplicativo que esperam resposta")
                    @RequestParam(defaultValue = "false")
                    boolean requested,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "false") boolean newestFirst,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return appointments.list(
                new AppointmentFilter(unitId, professionalId, clientId, status, requested, from, to),
                newestFirst,
                page,
                size);
    }

    @GetMapping("/appointments/{id}")
    @Operation(operationId = "getAppointment", summary = "Ver um agendamento e seu histórico")
    public AppointmentDtos.DetailsResponse get(@PathVariable UUID id) {
        return appointments.get(id);
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createAppointment", summary = "Agendar")
    public AppointmentDtos.Response create(@Valid @RequestBody AppointmentDtos.CreateRequest request) {
        return appointments.create(request);
    }

    @PatchMapping("/appointments/{id}")
    @Operation(operationId = "updateAppointment", summary = "Remarcar, trocar serviços ou editar as observações")
    public AppointmentDtos.Response update(
            @PathVariable UUID id, @Valid @RequestBody AppointmentDtos.UpdateRequest request) {
        return appointments.update(id, request);
    }

    @PutMapping("/appointments/{id}/status")
    @Operation(
            operationId = "changeAppointmentStatus",
            summary = "Confirmar, registrar chegada, concluir, cancelar ou marcar falta")
    public AppointmentDtos.Response changeStatus(
            @PathVariable UUID id, @Valid @RequestBody AppointmentDtos.StatusRequest request) {
        return appointments.changeStatus(id, request);
    }
}
