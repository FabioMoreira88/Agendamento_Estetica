package com.agendamentoestetica.scheduling.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

public final class OwnClientDtos {

    private OwnClientDtos() {}

    @Schema(name = "OwnClient")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name) {}
}
