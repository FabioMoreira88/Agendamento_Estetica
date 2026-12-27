package com.agendamentoestetica.identity.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** Um perfil do usuário e o que ele permite naquela unidade. */
record AccessGrant(
        @Schema(description = "Ausente quando o perfil vale em todas as unidades") UUID unitId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) RoleCode role,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> permissions) {}
