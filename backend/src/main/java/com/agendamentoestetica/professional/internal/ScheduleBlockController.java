package com.agendamentoestetica.professional.internal;

import com.agendamentoestetica.shared.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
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

/** As permissões dependem da unidade, então são conferidas em {@link ScheduleBlockService}. */
@RestController
@RequestMapping("/api/v1/schedule-blocks")
@Tag(name = "Folgas e bloqueios")
class ScheduleBlockController {

    private final ScheduleBlockService blocks;

    ScheduleBlockController(ScheduleBlockService blocks) {
        this.blocks = blocks;
    }

    @GetMapping
    @Operation(operationId = "listScheduleBlocks", summary = "Listar bloqueios que tocam um período, pelo início")
    PageResponse<ScheduleBlockDtos.Response> list(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false)
                    @Parameter(description = "Inclui os fechamentos das unidades em que a pessoa atua")
                    UUID professionalId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return blocks.list(unitId, professionalId, from, to, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createScheduleBlock", summary = "Bloquear um período")
    ScheduleBlockDtos.Response create(@Valid @RequestBody ScheduleBlockDtos.CreateRequest request) {
        return blocks.create(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "deleteScheduleBlock", summary = "Liberar um período bloqueado")
    void delete(@PathVariable UUID id) {
        blocks.delete(id);
    }
}
