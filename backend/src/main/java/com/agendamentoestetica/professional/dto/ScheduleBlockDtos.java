package com.agendamentoestetica.professional.dto;

import com.agendamentoestetica.organization.UnitSummary;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.UUID;

public final class ScheduleBlockDtos {

    private ScheduleBlockDtos() {}

    @Schema(name = "CreateScheduleBlockRequest")
    public record CreateRequest(
            @NotNull UUID unitId,
            @Schema(description = "Ausente quando a unidade inteira fecha") UUID professionalId,
            @NotNull
                    @Schema(
                            type = "string",
                            description = "Horário local da unidade, sem fuso",
                            example = "2027-01-04T09:00")
                    LocalDateTime startsAt,
            @NotNull
                    @Schema(
                            type = "string",
                            description = "Horário local da unidade, sem fuso",
                            example = "2027-01-04T12:00")
                    LocalDateTime endsAt,
            @Size(max = 200) String reason) {}

    @Schema(name = "BlockedProfessional")
    public record ProfessionalReference(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name) {}

    @Schema(name = "ScheduleBlock")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(description = "Ausente quando a unidade inteira fecha") ProfessionalReference professional,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Horário local da unidade", type = "string") String startsAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Horário local da unidade", type = "string") String endsAt,
            String reason,
            @Schema(description = "Só na resposta desta mudança: agendamentos futuros atingidos, que continuam marcados")
                    Long affectedAppointments) {}
}
