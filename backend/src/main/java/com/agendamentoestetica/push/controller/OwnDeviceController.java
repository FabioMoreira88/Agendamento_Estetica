package com.agendamentoestetica.push.controller;

import com.agendamentoestetica.push.dto.OwnDeviceDtos;
import com.agendamentoestetica.push.service.OwnDeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/device")
@Tag(name = "Área do cliente")
public class OwnDeviceController {

    private final OwnDeviceService devices;

    public OwnDeviceController(OwnDeviceService devices) {
        this.devices = devices;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            operationId = "registerMyDevice",
            summary = "Receber avisos neste celular",
            description = "Vale até sair da conta. Repetir com outro endereço troca o anterior")
    public void register(@Valid @RequestBody OwnDeviceDtos.RegisterRequest request) {
        devices.register(request.token());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "removeMyDevice", summary = "Parar de receber avisos neste celular")
    public void remove() {
        devices.remove();
    }
}
