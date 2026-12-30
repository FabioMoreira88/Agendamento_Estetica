package com.agendamentoestetica.organization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public final class CompanySettingDtos {

    private CompanySettingDtos() {}

    @Schema(name = "CompanySettingsRequest")
    public record Request(
            @NotNull @Schema(description = "Desligar não apaga as comissões já geradas") Boolean commissionsEnabled) {}

    @Schema(name = "CompanySettings")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se um serviço concluído gera comissão")
                    boolean commissionsEnabled) {}
}
