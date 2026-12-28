package com.agendamentoestetica.scheduling.controller;

import com.agendamentoestetica.scheduling.dto.AppointmentDtos;
import com.agendamentoestetica.scheduling.dto.OnlineBookingDtos;
import com.agendamentoestetica.scheduling.service.ClientBookingService;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Só quem tem conta de cliente chega aqui. {@link ClientBookingService} confere, e limita aos cadastros da conta. */
@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "Área do cliente")
public class ClientBookingController {

    private final ClientBookingService bookings;

    public ClientBookingController(ClientBookingService bookings) {
        this.bookings = bookings;
    }

    @GetMapping("/units")
    @Operation(operationId = "listOnlineUnits", summary = "Ver as unidades, com telefone e endereço")
    public List<OnlineBookingDtos.UnitResponse> listUnits() {
        return bookings.listUnits();
    }

    @GetMapping("/services")
    @Operation(operationId = "listOnlineServices", summary = "Ver os serviços e preços de uma unidade")
    public List<OnlineBookingDtos.ServiceResponse> listServices(@RequestParam UUID unitId) {
        return bookings.listServices(unitId);
    }

    @PostMapping("/availability")
    @Operation(
            operationId = "searchOwnAvailability",
            summary = "Consultar os horários que o cliente pode pedir em um dia",
            description = "Só consulta. Usa POST porque recebe a lista de serviços na ordem.")
    public List<AppointmentDtos.Slot> searchAvailability(
            @Valid @RequestBody AppointmentDtos.AvailabilityRequest request) {
        return bookings.searchAvailability(request);
    }

    @GetMapping("/appointments")
    @Operation(operationId = "listMyAppointments", summary = "Listar os próprios horários")
    public PageResponse<OnlineBookingDtos.OwnAppointment> list(
            @Parameter(description = "Verdadeiro para os próximos, falso para o histórico")
                    @RequestParam(defaultValue = "true")
                    boolean upcoming,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return bookings.list(upcoming, page, size);
    }

    @GetMapping("/appointments/{id}")
    @Operation(operationId = "getMyAppointment", summary = "Ver um horário próprio")
    public OnlineBookingDtos.OwnAppointment get(@PathVariable UUID id) {
        return bookings.get(id);
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "requestAppointment",
            summary = "Pedir um horário",
            description = "O horário fica guardado enquanto a recepção não responde")
    public OnlineBookingDtos.OwnAppointment book(@Valid @RequestBody OnlineBookingDtos.BookRequest request) {
        return bookings.book(request);
    }

    @PostMapping("/appointments/{id}/rescheduling")
    @Operation(
            operationId = "rescheduleMyAppointment",
            summary = "Pedir outro horário para um atendimento",
            description = "Libera o horário anterior e volta a esperar a recepção")
    public OnlineBookingDtos.OwnAppointment reschedule(
            @PathVariable UUID id, @Valid @RequestBody OnlineBookingDtos.RescheduleRequest request) {
        return bookings.reschedule(id, request);
    }

    @PostMapping("/appointments/{id}/cancellation")
    @Operation(operationId = "cancelMyAppointment", summary = "Cancelar um horário próprio")
    public OnlineBookingDtos.OwnAppointment cancel(
            @PathVariable UUID id, @Valid @RequestBody OnlineBookingDtos.CancelRequest request) {
        return bookings.cancel(id, request);
    }
}
