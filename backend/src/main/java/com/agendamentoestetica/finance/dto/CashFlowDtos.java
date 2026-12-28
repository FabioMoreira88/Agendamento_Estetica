package com.agendamentoestetica.finance.dto;

import com.agendamentoestetica.finance.enums.CashFlowCategory;
import com.agendamentoestetica.organization.UnitSummary;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class CashFlowDtos {

    private CashFlowDtos() {}

    @Schema(name = "CashFlowTotal")
    public record CategoryResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) CashFlowCategory category,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "O que já entrou, ou saiu com sinal negativo")
                    BigDecimal done,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "O que ainda deve entrar ou sair. O atrasado conta em hoje")
                    BigDecimal expected) {}

    @Schema(name = "CashFlowDay")
    public record DayResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate day,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal received,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal paid,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal expectedIn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal expectedOut,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Saldo no fim do dia, com as previsões")
                    BigDecimal balance) {}

    @Schema(name = "CashFlow")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate from,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate to,
            @Schema(description = "Saldo no começo do período. Ausente se faltar o saldo inicial de alguma unidade")
                    BigDecimal openingBalance,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Sem saldo inicial, é só o resultado do período")
                    BigDecimal closingBalance,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<CategoryResponse> totals,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Só os dias com movimento")
                    List<DayResponse> days,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "O que os clientes devem hoje, sem data prevista")
                    BigDecimal owedByClients,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Comissões que já podem ser pagas, sem data prevista")
                    BigDecimal payableCommissions) {}

    @Schema(name = "OpeningBalance")
    public record OpeningBalanceResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            BigDecimal amount,
            LocalDate asOf) {}

    @Schema(name = "ChangeOpeningBalanceRequest")
    public record OpeningBalanceRequest(
            @NotNull
                    @Digits(integer = 10, fraction = 2)
                    @Schema(description = "Soma das contas e do dinheiro. Negativo se a conta estava no vermelho")
                    BigDecimal amount,
            @NotNull @Schema(description = "Dia em que o valor valia, antes de qualquer movimento dele")
                    LocalDate asOf) {}
}
