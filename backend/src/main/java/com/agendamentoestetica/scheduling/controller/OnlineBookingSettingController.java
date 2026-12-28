package com.agendamentoestetica.scheduling.controller;

import com.agendamentoestetica.scheduling.dto.OnlineBookingDtos;
import com.agendamentoestetica.scheduling.service.OnlineBookingSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade, então são conferidas no serviço. */
@RestController
@RequestMapping("/api/v1/online-booking-settings")
@Tag(name = "Agenda")
public class OnlineBookingSettingController {

    private final OnlineBookingSettingService settings;

    public OnlineBookingSettingController(OnlineBookingSettingService settings) {
        this.settings = settings;
    }

    @GetMapping
    @Operation(
            operationId = "listOnlineBookingSettings",
            summary = "Ver o que os clientes marcam sozinhos em cada unidade")
    public List<OnlineBookingDtos.SettingResponse> list() {
        return settings.list();
    }

    @PutMapping("/{unitId}")
    @Operation(
            operationId = "changeOnlineBookingSetting",
            summary = "Mudar o que os clientes marcam sozinhos em uma unidade",
            description = "Não altera os pedidos já feitos")
    public OnlineBookingDtos.SettingResponse change(
            @PathVariable UUID unitId, @Valid @RequestBody OnlineBookingDtos.SettingRequest request) {
        return settings.change(unitId, request);
    }
}
