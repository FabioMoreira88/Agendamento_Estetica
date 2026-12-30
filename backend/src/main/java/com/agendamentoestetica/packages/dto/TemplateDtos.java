package com.agendamentoestetica.packages.dto;

import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.organization.UnitSummary;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class TemplateDtos {

    private TemplateDtos() {}

    @Schema(name = "CreatePackageTemplateRequest")
    public record CreateRequest(
            @NotNull @Schema(description = "Unidade que oferece o pacote. Não muda depois") UUID unitId,
            @NotBlank @Size(max = 80) String name,
            @NotNull @Min(1) @Max(1825) @Schema(description = "Contados a partir da venda") Integer validityDays,
            @NotNull @Size(min = 1, max = 10) List<@Valid @NotNull ItemRequest> items) {}

    @Schema(name = "UpdatePackageTemplateRequest")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da mudança") Long version,
            @NotBlank @Size(max = 80) String name,
            @NotNull @Min(1) @Max(1825) @Schema(description = "Contados a partir da venda") Integer validityDays,
            @NotNull @Size(min = 1, max = 10) List<@Valid @NotNull ItemRequest> items,
            @NotNull @Schema(description = "Um modelo desativado não pode ser vendido") Boolean active) {}

    @Schema(name = "PackageTemplateItemRequest")
    public record ItemRequest(
            @NotNull UUID serviceId,
            @NotNull @Min(1) @Max(100) Integer sessions,
            @NotNull
                    @DecimalMin("0")
                    @Digits(integer = 10, fraction = 2)
                    @Schema(description = "De todas as sessões do serviço, e não de uma")
                    BigDecimal price) {}

    @Schema(name = "PackageTemplateItem")
    public record ItemResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ServiceSummary service,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int sessions,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "De todas as sessões do serviço")
                    BigDecimal price) {}

    @Schema(name = "PackageTemplate")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Unidade que oferece o pacote")
                    UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int validityDays,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ItemResponse> items,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal price,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "As mesmas sessões, pelo preço avulso de hoje")
                    BigDecimal regularPrice,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Falso se o modelo, a unidade ou um dos serviços foi desativado")
                    boolean sellable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}
}
