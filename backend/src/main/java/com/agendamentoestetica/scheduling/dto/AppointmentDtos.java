package com.agendamentoestetica.scheduling.dto;

import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.scheduling.enums.AppointmentEventType;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.scheduling.enums.CancelledBy;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class AppointmentDtos {

    private AppointmentDtos() {}

    @Schema(name = "AvailabilityRequest")
    public record AvailabilityRequest(
            @NotNull UUID unitId,
            @NotNull LocalDate date,
            @NotEmpty @Size(max = 10) @Schema(description = "Na ordem em que serão feitos")
                    List<@Valid @NotNull ServiceChoice> items,
            @Schema(description = "Agendamento que está sendo remarcado") UUID appointmentId) {}

    @Schema(name = "ServiceChoice")
    public record ServiceChoice(
            @NotNull UUID serviceId,
            @Schema(description = "Ausente quando qualquer profissional serve") UUID professionalId) {}

    @Schema(name = "AvailableSlot")
    public record Slot(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String startsAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String endsAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Quem faz cada serviço, na mesma ordem")
                    List<Reference> professionals) {}

    @Schema(name = "NamedReference")
    public record Reference(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name) {}

    @Schema(name = "BookedService")
    public record ItemRequest(@NotNull UUID serviceId, @NotNull UUID professionalId) {}

    @Schema(name = "CreateAppointmentRequest")
    public record CreateRequest(
            @NotNull UUID unitId,
            @NotNull UUID clientId,
            @NotNull
                    @Schema(
                            type = "string",
                            description = "Horário local da unidade, sem fuso",
                            example = "2027-01-04T09:00")
                    LocalDateTime startsAt,
            @NotEmpty @Size(max = 10) @Schema(description = "Na ordem em que serão feitos")
                    List<@Valid @NotNull ItemRequest> items,
            @Size(max = 1000) String notes,
            @Schema(description = "Confirma a marcação mesmo que o cliente tenha outro atendimento no horário")
                    boolean allowClientOverlap,
            @Schema(description = "Pedido da lista de espera que este agendamento atende") UUID waitlistEntryId) {}

    @Schema(name = "UpdateAppointmentRequest", description = "Campos ausentes ficam como estão")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @Schema(
                            type = "string",
                            description = "Horário local da unidade, sem fuso",
                            example = "2027-01-04T09:00")
                    LocalDateTime startsAt,
            @Size(min = 1, max = 10)
                    @Schema(description = "Substitui a lista inteira. Serviços mantidos conservam preço e duração")
                    List<@Valid @NotNull ItemRequest> items,
            @Size(max = 1000) @Schema(description = "Texto vazio remove as observações") String notes,
            boolean allowClientOverlap) {}

    @Schema(name = "ChangeAppointmentStatusRequest")
    public record StatusRequest(
            @NotNull @Schema(description = "Versão lida antes da mudança") Long version,
            @NotNull AppointmentStatus status,
            @Size(max = 300) @Schema(description = "Obrigatório ao cancelar") String reason,
            @Schema(description = "Obrigatório ao cancelar. Decide o que acontece com o sinal")
                    CancelledBy cancelledBy) {}

    @Schema(name = "AppointmentClient")
    public record ClientResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(description = "Só para quem vê a agenda da unidade") String phone) {}

    @Schema(name = "AppointmentItem")
    public record ItemResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Reference service,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Reference professional,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> resources,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal price,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String startsAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String endsAt) {}

    @Schema(name = "Appointment")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ClientResponse client,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AppointmentStatus status,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String startsAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String endsAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ItemResponse> items,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal totalPrice,
            String notes,
            @Schema(description = "Quando o cliente pediu pelo aplicativo. Ausente depois da resposta da recepção")
                    Instant requestedAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Situações para as quais você pode mudar")
                    List<AppointmentStatus> nextStatuses,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se você pode remarcar")
                    boolean editable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}

    @Schema(name = "AppointmentEvent")
    public record EventResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant occurredAt,
            String actorName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AppointmentEventType type,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AppointmentStatus status,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", description = "Horário local da unidade")
                    String startsAt,
            String reason,
            CancelledBy cancelledBy) {}

    @Schema(name = "AppointmentDetails")
    public record DetailsResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Response appointment,
            String clientPreferences,
            String clientNotes,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<EventResponse> history) {}
}
