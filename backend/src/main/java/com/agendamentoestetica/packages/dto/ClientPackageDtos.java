package com.agendamentoestetica.packages.dto;

import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.packages.enums.PackageStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ClientPackageDtos {

    private ClientPackageDtos() {}

    @Schema(name = "SellPackageRequest")
    public record SellRequest(
            @NotNull @Schema(description = "Gerado por quem envia. Repetir o mesmo pedido não vende em dobro")
                    UUID requestId,
            @NotNull UUID unitId,
            @NotNull UUID clientId,
            @NotNull UUID templateId) {}

    @Schema(name = "ExtendPackageRequest")
    public record ExtendRequest(
            @NotNull @Schema(description = "Versão lida antes da mudança") Long version,
            @NotNull @Schema(description = "Último dia em que uma sessão pode ser usada") LocalDate expiresOn,
            @NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "CancelPackageRequest")
    public record CancelRequest(
            @NotNull @Schema(description = "Versão lida antes da mudança") Long version,
            @NotNull
                    @DecimalMin("0")
                    @Digits(integer = 10, fraction = 2)
                    @Schema(description = "Crédito mostrado na tela. O cancelamento é recusado se ele tiver mudado")
                    BigDecimal expectedCredit,
            @NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "PackageClient")
    public record ClientResponse(@Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name) {}

    @Schema(name = "ClientPackageItem")
    public record ItemResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID serviceId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String description,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int sessions,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int used,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int remaining) {}

    @Schema(name = "ClientPackage")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Unidade que vendeu. O pacote vale em todas")
                    UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ClientResponse client,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID templateId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PackageStatus status,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate soldOn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate expiresOn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ItemResponse> items,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int remaining,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID saleId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal total,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal paid,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "O que falta pagar") BigDecimal balance,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}

    @Schema(name = "PackageSession")
    public record SessionResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID appointmentId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String description,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int number,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String professionalName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String unitName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate usedOn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal value) {}

    @Schema(name = "PackageExtension")
    public record ExtensionResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate from,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate to,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String reason,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant extendedAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String extendedBy) {}

    @Schema(
            name = "PackageCancellationPreview",
            description = "O que acontece com o dinheiro se o pacote for cancelado")
    public record CancellationPreview(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Valor das sessões já usadas")
                    BigDecimal used,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Pago a mais, que vira crédito do cliente")
                    BigDecimal credit,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "O que o cliente ainda deve pelas sessões usadas")
                    BigDecimal owed) {}

    @Schema(name = "PackageCancellation")
    public record CancellationResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant cancelledAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String cancelledBy,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String reason) {}

    @Schema(name = "ClientPackageDetails")
    public record DetailsResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Response clientPackage,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String soldBy,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<SessionResponse> sessions,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ExtensionResponse> extensions,
            @Schema(description = "Ausente se o pacote não pode ser cancelado") CancellationPreview cancellationPreview,
            CancellationResponse cancellation) {}

    @Schema(name = "PackageCoverage", description = "Sessão de pacote que cobre um serviço do atendimento")
    public record CoverageResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID serviceId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID packageId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String packageName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Número da sessão, a partir de 1")
                    int number,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int sessions,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate expiresOn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Falso enquanto o cliente não chega")
                    boolean used,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "O que falta pagar do pacote")
                    BigDecimal packageBalance) {}
}
