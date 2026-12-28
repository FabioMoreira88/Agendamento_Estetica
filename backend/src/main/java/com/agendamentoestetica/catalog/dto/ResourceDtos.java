package com.agendamentoestetica.catalog.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class ResourceDtos {

    private ResourceDtos() {}

    @Schema(name = "CreateResourceRequest")
    public record CreateRequest(@NotNull UUID unitId, @NotNull UUID typeId, @NotBlank @Size(max = 80) String name) {}

    @Schema(name = "UpdateResourceRequest", description = "Campos ausentes ficam como estão")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @Size(min = 1, max = 80) @Pattern(regexp = ".*\\S.*", message = "não deve estar em branco") String name,
            Boolean active) {}

    @Schema(name = "Resource")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID unitId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String unitName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ServiceDtos.LabelReference type,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
}
