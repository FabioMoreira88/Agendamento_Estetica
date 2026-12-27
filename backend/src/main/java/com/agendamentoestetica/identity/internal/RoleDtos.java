package com.agendamentoestetica.identity.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;

final class RoleDtos {

    private RoleDtos() {}

    @Schema(name = "Role")
    record RoleResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) RoleCode code,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se as permissões podem mudar")
                    boolean editable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Vale sempre na empresa inteira")
                    boolean companyWide,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se você pode dar este perfil")
                    boolean assignable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> permissions) {}

    @Schema(name = "Permission")
    record PermissionResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String code,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String description,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Exclusiva do Administrador")
                    boolean adminOnly) {}

    record UpdatePermissionsRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @NotNull @Schema(description = "Lista completa; o que faltar é retirado") Set<@NotNull String> permissions) {}
}
