package com.agendamentoestetica.scheduling.dto;

import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class CalendarDtos {

    private CalendarDtos() {}

    @Schema(name = "Calendar")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ProfessionalColumn> professionals,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Um por serviço. Cancelamentos e faltas ficam de fora, porque liberam o horário")
                    List<Event> events,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Block> blocks) {}

    @Schema(name = "CalendarProfessional")
    public record ProfessionalColumn(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Period> workPeriods) {}

    @Schema(name = "CalendarWorkPeriod")
    public record Period(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) DayOfWeek day,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String startsAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String endsAt) {}

    @Schema(name = "CalendarEvent")
    public record Event(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID appointmentId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID professionalId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AppointmentStatus status,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String clientName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String serviceName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String startsAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String endsAt) {}

    @Schema(name = "CalendarBlock")
    public record Block(
            @Schema(description = "Ausente quando vale para a unidade inteira") UUID professionalId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String startsAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String endsAt) {}

    @Schema(name = "CalendarDay")
    public record Day(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate date,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Agendamentos do dia, sem os cancelamentos e as faltas")
                    long appointments,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Quantos ainda não foram confirmados")
                    long pending,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Bloqueado do começo ao fim do dia")
                    boolean closed) {}
}
