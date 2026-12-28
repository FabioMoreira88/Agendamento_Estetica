package com.agendamentoestetica.client.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public final class OwnNoticeDtos {

    private OwnNoticeDtos() {}

    @Schema(name = "OwnNoticeSetting")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se aceita avisos pelo WhatsApp")
                    boolean whatsapp,
            @Schema(description = "Número que recebe os avisos. Ausente quando o cadastro não tem telefone")
                    String number) {}

    @Schema(name = "ChangeOwnNoticeSettingRequest")
    public record ChangeRequest(@NotNull Boolean whatsapp) {}
}
