package com.agendamentoestetica.notifications.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import com.agendamentoestetica.notifications.enums.AttemptResult;
import com.agendamentoestetica.notifications.enums.Channel;
import com.agendamentoestetica.notifications.enums.DeliveryStatus;
import com.agendamentoestetica.notifications.enums.NotificationType;
import com.agendamentoestetica.notifications.enums.SkipReason;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.whatsapp.enums.TemplateStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class NotificationDtos {

    private NotificationDtos() {}

    /** @param subjectId o agendamento, a conta, o pagamento, o sinal ou o pacote, conforme o tipo */
    @Schema(name = "Notification")
    public record Response(
            @Schema(requiredMode = REQUIRED) UUID id,
            @Schema(requiredMode = REQUIRED) UnitSummary unit,
            @Schema(requiredMode = REQUIRED) UUID clientId,
            @Schema(requiredMode = REQUIRED) String clientName,
            @Schema(requiredMode = REQUIRED) NotificationType type,
            @Schema(requiredMode = REQUIRED) String title,
            @Schema(requiredMode = REQUIRED) String body,
            @Schema(requiredMode = REQUIRED) Instant createdAt,
            @Schema(requiredMode = REQUIRED) List<DeliveryResponse> deliveries) {}

    @Schema(name = "NotificationDelivery")
    public record DeliveryResponse(
            @Schema(requiredMode = REQUIRED) Channel channel,
            @Schema(requiredMode = REQUIRED) DeliveryStatus status,
            @Schema(description = "Só quando o aviso não foi enviado") SkipReason skipReason,
            @Schema(description = "Próxima tentativa") Instant nextTryAt,
            Instant finishedAt,
            @Schema(description = "Quando chegou ao aparelho. Só o WhatsApp informa") Instant deliveredAt,
            @Schema(requiredMode = REQUIRED, description = "Se uma pessoa autorizada pode pedir o reenvio")
                    boolean retryable,
            @Schema(requiredMode = REQUIRED) List<AttemptResponse> attempts) {}

    @Schema(name = "NotificationAttempt")
    public record AttemptResponse(
            @Schema(requiredMode = REQUIRED) Instant attemptedAt,
            @Schema(requiredMode = REQUIRED) AttemptResult result) {}

    @Schema(name = "NotificationSetting")
    public record SettingResponse(
            @Schema(requiredMode = REQUIRED) UnitSummary unit,
            @Schema(requiredMode = REQUIRED) boolean appEnabled,
            @Schema(requiredMode = REQUIRED, description = "Se o servidor pode avisar pelo aplicativo")
                    boolean appConfigured,
            @Schema(requiredMode = REQUIRED) boolean emailEnabled,
            @Schema(requiredMode = REQUIRED, description = "Se o servidor tem um serviço de e-mail configurado")
                    boolean emailConfigured,
            @Schema(requiredMode = REQUIRED) boolean whatsappEnabled,
            @Schema(requiredMode = REQUIRED, description = "Se o servidor tem o WhatsApp configurado")
                    boolean whatsappConfigured,
            @Schema(requiredMode = REQUIRED, description = "Horas entre o lembrete e o atendimento") int reminderHours,
            @Schema(requiredMode = REQUIRED, description = "Dias entre o aviso e o vencimento do pacote")
                    int packageDays,
            @Schema(requiredMode = REQUIRED) List<NotificationType> disabledTypes) {}

    @Schema(name = "ChangeNotificationSettingRequest")
    public record SettingRequest(
            @NotNull Boolean appEnabled,
            @NotNull Boolean emailEnabled,
            @NotNull Boolean whatsappEnabled,
            @NotNull @Min(1) @Max(168) Integer reminderHours,
            @NotNull @Min(1) @Max(90) Integer packageDays,
            @NotNull Set<@NotNull NotificationType> disabledTypes) {}

    @Schema(name = "WhatsAppText", description = "Um texto dos avisos e a situação dele na Meta")
    public record TextResponse(
            @Schema(requiredMode = REQUIRED) String title,
            @Schema(requiredMode = REQUIRED, description = "Com valores de exemplo") String example,
            @Schema(requiredMode = REQUIRED) TemplateStatus status,
            @Schema(
                            requiredMode = REQUIRED,
                            description = "Se a Meta o tratou como divulgação, que custa mais")
                    boolean marketing) {}
}
