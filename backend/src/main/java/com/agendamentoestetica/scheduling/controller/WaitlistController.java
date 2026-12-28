package com.agendamentoestetica.scheduling.controller;

import com.agendamentoestetica.scheduling.dto.WaitlistDtos;
import com.agendamentoestetica.scheduling.service.WaitlistService;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade, então são conferidas em {@link WaitlistService}. */
@RestController
@RequestMapping("/api/v1/waitlist")
@Tag(name = "Lista de espera")
public class WaitlistController {

    private final WaitlistService waitlist;

    public WaitlistController(WaitlistService waitlist) {
        this.waitlist = waitlist;
    }

    @GetMapping
    @Operation(operationId = "listWaitlist", summary = "Listar a espera por ordem de chegada")
    public PageResponse<WaitlistDtos.Response> list(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return waitlist.list(unitId, page, size);
    }

    @GetMapping("/matches")
    @Operation(
            operationId = "listWaitlistMatches",
            summary = "Ver quem cabe no horário liberado por um cancelamento ou uma falta")
    public List<WaitlistDtos.Match> findMatches(@RequestParam UUID appointmentId) {
        return waitlist.findMatches(appointmentId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createWaitlistEntry", summary = "Colocar um cliente na lista de espera")
    public WaitlistDtos.Response create(@Valid @RequestBody WaitlistDtos.CreateRequest request) {
        return waitlist.create(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "deleteWaitlistEntry", summary = "Tirar um cliente da lista de espera")
    public void delete(@PathVariable UUID id) {
        waitlist.delete(id);
    }
}
