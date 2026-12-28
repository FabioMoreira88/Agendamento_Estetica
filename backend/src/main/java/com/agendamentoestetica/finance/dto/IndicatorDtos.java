package com.agendamentoestetica.finance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

public final class IndicatorDtos {

    private IndicatorDtos() {}

    @Schema(name = "MonthIndicators")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "2027-01") String month,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Serviços pelo preço cheio, sessões de pacote e sinais retidos")
                    BigDecimal grossRevenue,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Sessões de pacote usadas no mês, pelo valor pago por elas. Já dentro do bruto")
                    BigDecimal packageSessions,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Já dentro do faturamento bruto")
                    BigDecimal keptDeposits,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal discounts,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal netRevenue,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Taxas das vendas do mês e diferenças nos depósitos")
                    BigDecimal cardFees,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Dos serviços feitos no mês, já pagas ou não")
                    BigDecimal commissions,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal variableExpenses,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal contributionMargin,
            @Schema(description = "Parte da receita líquida. Ausente em um mês sem receita")
                    BigDecimal contributionMarginPercent,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal fixedExpenses,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal operatingProfit,
            @Schema(description = "Parte da receita líquida. Ausente em um mês sem receita")
                    BigDecimal operatingProfitPercent) {}
}
