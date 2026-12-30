package com.agendamentoestetica.organization.dto;

import com.agendamentoestetica.organization.enums.UnitColor;
import com.agendamentoestetica.organization.validation.TimeZoneId;
import com.agendamentoestetica.shared.PhoneFormat;
import com.agendamentoestetica.shared.entity.Address;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class UnitDtos {

    private UnitDtos() {}

    @Schema(name = "CreateUnitRequest")
    public record CreateRequest(
            @NotBlank @Size(max = 120) String name,
            @Pattern(regexp = PhoneFormat.REGEX, message = PhoneFormat.MESSAGE) @Size(max = 20) String phone,
            @NotNull @TimeZoneId String timeZone,
            @Valid Address address,
            @Schema(description = "Ausente, a unidade fica com o roxo padrão") UnitColor color) {}

    @Schema(name = "UpdateUnitRequest", description = "Campos ausentes ficam como estão")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @Size(min = 1, max = 120) @Pattern(regexp = ".*\\S.*", message = "não deve estar em branco") String name,
            @Schema(description = "Texto vazio remove o telefone")
                    @Pattern(regexp = PhoneFormat.REGEX_OR_EMPTY, message = PhoneFormat.MESSAGE)
                    @Size(max = 20)
                    String phone,
            @TimeZoneId String timeZone,
            @Valid @Schema(description = "Substitui o endereço inteiro") Address address,
            Boolean active,
            UnitColor color) {}

    @Schema(name = "Unit")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            String phone,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String timeZone,
            Address address,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitColor color,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {}
}
