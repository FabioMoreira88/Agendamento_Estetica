package com.agendamentoestetica.organization.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

final class UnitDtos {

    private static final String PHONE = "\\+?[0-9 ()-]{8,20}";
    private static final String PHONE_MESSAGE = "deve ser um telefone com DDD";

    private UnitDtos() {}

    @Schema(name = "CreateUnitRequest")
    record CreateRequest(
            @NotBlank @Size(max = 120) String name,
            @Pattern(regexp = PHONE, message = PHONE_MESSAGE) @Size(max = 20) String phone,
            @NotNull @TimeZoneId String timeZone,
            @Valid Address address) {}

    @Schema(name = "UpdateUnitRequest", description = "Campos ausentes ficam como estão")
    record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @Size(min = 1, max = 120) @Pattern(regexp = ".*\\S.*", message = "não deve estar em branco") String name,
            @Schema(description = "Texto vazio remove o telefone")
                    @Pattern(regexp = "|" + PHONE, message = PHONE_MESSAGE)
                    @Size(max = 20)
                    String phone,
            @TimeZoneId String timeZone,
            @Valid @Schema(description = "Substitui o endereço inteiro") Address address,
            Boolean active) {}

    @Schema(name = "Unit")
    record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            String phone,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String timeZone,
            Address address,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {}
}
