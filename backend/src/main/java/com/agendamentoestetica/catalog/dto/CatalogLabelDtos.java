package com.agendamentoestetica.catalog.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class CatalogLabelDtos {

    private CatalogLabelDtos() {}

    @Schema(name = "CreateCatalogLabelRequest")
    public record CreateRequest(@NotBlank @Size(max = 80) String name) {}

    @Schema(name = "UpdateCatalogLabelRequest", description = "Campos ausentes ficam como estão")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @Size(min = 1, max = 80) @Pattern(regexp = ".*\\S.*", message = "não deve estar em branco") String name,
            Boolean active) {}

    @Schema(name = "CatalogLabel")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
}
