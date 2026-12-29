package com.agendamentoestetica.organization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

public final class UnitImageDtos {

    private UnitImageDtos() {}

    @Schema(name = "UnitImage")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Muda a cada troca de imagem") UUID id,
            @Schema(description = "Ausente na imagem da empresa, usada pelas unidades sem imagem própria")
                    UUID unitId) {}
}
