package com.agendamentoestetica.health.internal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem de quem atende o cliente, então são conferidas em {@link HealthRecordService}. */
@RestController
@RequestMapping("/api/v1/clients/{clientId}/health-record")
@Tag(name = "Ficha de saúde")
class HealthRecordController {

    private final HealthRecordService records;

    HealthRecordController(HealthRecordService records) {
        this.records = records;
    }

    @GetMapping
    @Operation(
            operationId = "openHealthRecord",
            summary = "Abrir a ficha de saúde",
            description = "Cada abertura fica registrada na auditoria")
    HealthRecordDtos.Response open(@PathVariable UUID clientId) {
        return records.open(clientId);
    }

    @PutMapping
    @Operation(operationId = "saveHealthRecord", summary = "Salvar uma nova versão da ficha de saúde")
    HealthRecordDtos.Response save(
            @PathVariable UUID clientId, @Valid @RequestBody HealthRecordDtos.SaveRequest request) {
        return records.save(clientId, request);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "eraseHealthRecord", summary = "Apagar todas as versões, a pedido do cliente")
    void erase(@PathVariable UUID clientId) {
        records.erase(clientId);
    }
}
