package com.agendamentoestetica.organization;

import com.agendamentoestetica.organization.enums.UnitColor;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

public record UnitSummary(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String timeZone,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitColor color) {}
