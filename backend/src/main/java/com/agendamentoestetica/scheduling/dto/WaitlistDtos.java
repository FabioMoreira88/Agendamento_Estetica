package com.agendamentoestetica.scheduling.dto;

import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.scheduling.enums.DayPeriod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class WaitlistDtos {

    private WaitlistDtos() {}

    @Schema(name = "CreateWaitlistEntryRequest")
    public record CreateRequest(
            @NotNull UUID unitId,
            @NotNull UUID clientId,
            @NotNull UUID serviceId,
            @Schema(description = "Ausente quando qualquer profissional serve") UUID professionalId,
            @NotNull LocalDate firstDate,
            @NotNull LocalDate lastDate,
            @NotNull DayPeriod dayPeriod,
            @Size(max = 300) String notes) {}

    @Schema(name = "WaitlistEntry")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AppointmentDtos.ClientResponse client,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AppointmentDtos.Reference service,
            @Schema(description = "Ausente quando qualquer profissional serve") AppointmentDtos.Reference professional,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate firstDate,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate lastDate,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) DayPeriod dayPeriod,
            String notes,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt) {}

    @Schema(name = "WaitlistMatch")
    public record Match(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Response entry,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            type = "string",
                            description = "Primeiro horário em que cabe, no horário local da unidade")
                    String startsAt) {}
}
