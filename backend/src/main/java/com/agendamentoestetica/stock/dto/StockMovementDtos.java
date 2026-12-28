package com.agendamentoestetica.stock.dto;

import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.stock.enums.MeasureUnit;
import com.agendamentoestetica.stock.enums.StockOperationKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class StockMovementDtos {

    private StockMovementDtos() {}

    @Schema(name = "StockEntryRequest")
    public record EntryRequest(
            @NotNull @Schema(description = "Gerado por quem envia. Repetir o mesmo pedido não registra em dobro")
                    UUID requestId,
            @NotNull UUID unitId,
            UUID supplierId,
            @Size(max = 60) @Schema(description = "Número da nota ou do pedido") String document,
            @NotEmpty @Size(max = 50) List<@Valid @NotNull EntryItemRequest> items) {}

    @Schema(name = "StockEntryItemRequest")
    public record EntryItemRequest(
            @NotNull UUID productId,
            @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal quantity,
            @NotNull
                    @DecimalMin("0")
                    @Digits(integer = 8, fraction = 2)
                    @Schema(description = "Valor pago por toda a quantidade")
                    BigDecimal cost,
            @Size(max = 60) String lotCode,
            @Schema(description = "Obrigatória nos produtos com controle de validade") LocalDate expiresOn) {}

    @Schema(name = "StockExitRequest")
    public record ExitRequest(
            @NotNull @Schema(description = "Gerado por quem envia. Repetir o mesmo pedido não registra em dobro")
                    UUID requestId,
            @NotNull UUID unitId,
            @NotNull @Schema(description = "INTERNAL_USE, LOSS ou RETURN") StockOperationKind kind,
            @NotNull UUID productId,
            @Schema(description = "Ausente para tirar do saldo sem validade informada") UUID lotId,
            @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal quantity,
            @NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "StockCountRequest")
    public record CountRequest(
            @NotNull @Schema(description = "Gerado por quem envia. Repetir o mesmo pedido não registra em dobro")
                    UUID requestId,
            @NotNull UUID unitId,
            @NotBlank @Size(max = 300) String reason,
            @NotEmpty @Size(max = 200) List<@Valid @NotNull CountItemRequest> items) {}

    @Schema(name = "StockCountItemRequest")
    public record CountItemRequest(
            @NotNull UUID productId,
            @Schema(description = "Ausente para contar o que não tem validade informada") UUID lotId,
            @NotNull
                    @Digits(integer = 9, fraction = 3)
                    @Schema(description = "Quantidade mostrada na tela. A contagem é recusada se ela tiver mudado")
                    BigDecimal expected,
            @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal counted) {}

    @Schema(name = "ReverseStockEntryRequest")
    public record ReversalRequest(@NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "StockMovementProduct")
    public record ProductResponse(@Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) MeasureUnit measure) {}

    @Schema(name = "StockMovement")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "O mesmo em tudo o que foi registrado junto")
                    UUID operationId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) StockOperationKind kind,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ProductResponse product,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Positiva quando entra e negativa quando sai")
                    BigDecimal quantity,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Valor da quantidade, sem sinal")
                    BigDecimal cost,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal balanceAfter,
            String lotCode,
            LocalDate expiresOn,
            String supplierName,
            String document,
            String reason,
            @Schema(description = "Atendimento que usou o produto") UUID appointmentId,
            String serviceName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String createdBy,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Se é uma entrada que ainda pode ser desfeita")
                    boolean reversible) {}
}
