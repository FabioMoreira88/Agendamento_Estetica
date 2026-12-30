package com.agendamentoestetica.scheduling.dto;

import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.scheduling.enums.CancelledBy;
import com.agendamentoestetica.shared.entity.Address;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** O que o próprio cliente vê e envia, e o que a gerência define sobre isso. */
public final class OnlineBookingDtos {

    private OnlineBookingDtos() {}

    @Schema(name = "OnlineBookingSetting")
    public record SettingResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean enabled,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Antecedência mínima do pedido, em horas")
                    int leadHours,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Até quantos dias à frente o cliente pode marcar")
                    int daysAhead) {}

    @Schema(name = "ChangeOnlineBookingSettingRequest")
    public record SettingRequest(
            @NotNull Boolean enabled,
            @NotNull @Min(0) @Max(168) Integer leadHours,
            @NotNull @Min(1) @Max(365) Integer daysAhead) {}

    @Schema(name = "OnlineUnit")
    public record UnitResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            String phone,
            Address address,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Falso quando só a recepção marca nesta unidade")
                    boolean onlineBooking,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Falso quando ninguém atende na unidade os serviços do aplicativo")
                    boolean hasServices,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Até quantos dias à frente é possível marcar")
                    int daysAhead,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Antecedência, em horas, para mudar ou cancelar sozinho")
                    int noticeHours) {}

    @Schema(name = "OnlineService")
    public record ServiceResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            String description,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String category,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int durationMinutes,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal price,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Quem faz o serviço na unidade")
                    List<AppointmentDtos.Reference> professionals) {}

    @Schema(name = "RequestAppointmentRequest")
    public record BookRequest(
            @NotNull UUID unitId,
            @NotNull
                    @Schema(
                            type = "string",
                            description = "Um dos horários livres oferecidos, no horário local da unidade",
                            example = "2027-01-04T09:00")
                    LocalDateTime startsAt,
            @NotEmpty @Size(max = 10) @Schema(description = "Na ordem em que serão feitos")
                    List<AppointmentDtos.@Valid @NotNull ItemRequest> items) {}

    @Schema(name = "RescheduleOwnAppointmentRequest")
    public record RescheduleRequest(
            @NotNull @Schema(description = "Versão lida antes da mudança") Long version,
            @NotNull
                    @Schema(
                            type = "string",
                            description = "Um dos horários livres oferecidos, no horário local da unidade",
                            example = "2027-01-04T09:00")
                    LocalDateTime startsAt,
            @NotEmpty @Size(max = 10) @Schema(description = "Os mesmos serviços. Só quem atende pode mudar")
                    List<AppointmentDtos.@Valid @NotNull ItemRequest> items) {}

    @Schema(name = "CancelOwnAppointmentRequest")
    public record CancelRequest(
            @NotNull @Schema(description = "Versão lida antes da mudança") Long version,
            @Size(max = 300) String reason) {}

    @Schema(name = "OwnAppointmentItem")
    public record OwnItem(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AppointmentDtos.Reference service,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AppointmentDtos.Reference professional,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal price,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            type = "string",
                            description = "Horário local da unidade")
                    String startsAt,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            type = "string",
                            description = "Horário local da unidade")
                    String endsAt) {}

    @Schema(name = "OwnCancellation")
    public record OwnCancellation(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) CancelledBy cancelledBy,
            @Schema(description = "O que a recepção ou o próprio cliente escreveu. Ausente quando ninguém escreveu")
                    String reason) {}

    @Schema(name = "OwnAppointment")
    public record OwnAppointment(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AppointmentStatus status,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Se o pedido ainda espera a confirmação da recepção")
                    boolean awaitingReply,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            type = "string",
                            description = "Horário local da unidade")
                    String startsAt,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            type = "string",
                            description = "Horário local da unidade")
                    String endsAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<OwnItem> items,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal totalPrice,
            @Schema(
                            type = "string",
                            description = "Até quando o cliente muda sozinho, no horário local. Ausente depois do check-in")
                    String changeableUntil,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se ainda pode cancelar sozinho")
                    boolean cancellable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se ainda pode remarcar sozinho")
                    boolean reschedulable,
            @Schema(description = "Só no agendamento cancelado") OwnCancellation cancellation,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
}
