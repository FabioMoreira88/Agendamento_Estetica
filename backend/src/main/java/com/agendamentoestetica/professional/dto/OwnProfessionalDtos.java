package com.agendamentoestetica.professional.dto;

import com.agendamentoestetica.organization.UnitSummary;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

public final class OwnProfessionalDtos {

    private OwnProfessionalDtos() {}

    @Schema(name = "OwnProfessional")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Unidades ativas em que atende")
                    List<UnitSummary> units) {}
}
