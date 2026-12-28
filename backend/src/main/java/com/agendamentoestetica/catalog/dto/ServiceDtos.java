package com.agendamentoestetica.catalog.dto;

import com.agendamentoestetica.catalog.entity.ServiceCosts;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class ServiceDtos {

    private ServiceDtos() {}

    @Schema(name = "CreateServiceRequest")
    public record CreateRequest(
            @NotNull UUID categoryId,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 2000) String description,
            @NotNull @Min(5) @Max(720) Integer durationMinutes,
            @Min(0) @Max(240) @Schema(description = "Intervalo depois do atendimento") int bufferMinutes,
            @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal price,
            @Valid ServiceCosts costs,
            @Size(max = 10) Set<@NotNull UUID> resourceTypeIds,
            @Schema(description = "Se o cliente marca pelo aplicativo. Ausente significa que sim")
                    Boolean onlineBooking) {}

    @Schema(name = "UpdateServiceRequest", description = "Campos ausentes ficam como estão")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            UUID categoryId,
            @Size(min = 1, max = 120) @Pattern(regexp = ".*\\S.*", message = "não deve estar em branco") String name,
            @Size(max = 2000) @Schema(description = "Texto vazio remove a descrição") String description,
            @Min(5) @Max(720) Integer durationMinutes,
            @Min(0) @Max(240) Integer bufferMinutes,
            @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal price,
            @Valid @Schema(description = "Substitui custo e comissão juntos") ServiceCosts costs,
            @Size(max = 10) @Schema(description = "Substitui a lista inteira") Set<@NotNull UUID> resourceTypeIds,
            Boolean onlineBooking,
            Boolean active) {}

    @Schema(name = "LabelReference")
    public record LabelReference(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name) {}

    @Schema(name = "Service")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LabelReference category,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            String description,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int durationMinutes,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int bufferMinutes,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal price,
            @Schema(description = "Só para quem pode editar o catálogo") ServiceCosts costs,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<LabelReference> resourceTypes,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se o cliente marca pelo aplicativo")
                    boolean onlineBooking,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
}
