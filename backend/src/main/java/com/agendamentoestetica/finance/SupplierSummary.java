package com.agendamentoestetica.finance;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

public record SupplierSummary(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active) {}
