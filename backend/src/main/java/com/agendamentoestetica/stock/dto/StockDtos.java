package com.agendamentoestetica.stock.dto;

import com.agendamentoestetica.stock.enums.StockAlert;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class StockDtos {

    private StockDtos() {}

    @Schema(name = "StockLot")
    public record LotResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(description = "Ausente se não foi informado") String code,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate expiresOn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal quantity,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean expired) {}

    @Schema(name = "StockItem", description = "Um produto em uma unidade")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ProductDtos.Response product,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Fica negativo quando um atendimento usa mais do que havia registrado")
                    BigDecimal quantity,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal minimum,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal averageCost,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Quantidade pelo custo médio")
                    BigDecimal value,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Do que vence antes para o que vence depois")
                    List<LotResponse> lots,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Parte do saldo sem validade informada")
                    BigDecimal withoutLot,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<StockAlert> alerts) {}

    @Schema(name = "StockSummary")
    public record SummaryResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Saldo pelo custo médio")
                    BigDecimal value,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long negative,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long belowMinimum,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long expiring) {}

    @Schema(name = "SetStockMinimumRequest")
    public record MinimumRequest(
            @NotNull UUID unitId,
            @NotNull
                    @DecimalMin("0")
                    @Digits(integer = 9, fraction = 3)
                    @Schema(description = "Abaixo dele aparece um aviso. Zero desliga o aviso")
                    BigDecimal minimum) {}
}
