package com.agendamentoestetica.finance.dto;

import com.agendamentoestetica.finance.enums.CardReceivableStatus;
import com.agendamentoestetica.finance.enums.MovementType;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class CardDtos {

    private CardDtos() {}

    /** Usado no pedido e na resposta. */
    @Schema(name = "CardRate")
    public record Rate(
            @NotNull @Schema(description = "DEBIT_CARD, CREDIT_CARD ou PAYMENT_LINK") PaymentMethod method,
            @NotNull @Min(1) @Max(12) @Schema(description = "Mais de uma só no cartão de crédito") Integer installments,
            @NotNull @DecimalMin("0") @DecimalMax("50") @Digits(integer = 2, fraction = 2) BigDecimal percent,
            @NotNull @Min(0) @Max(60) @Schema(description = "Dias da venda até cair a primeira parcela")
                    Integer days) {}

    @Schema(name = "ChangeCardTermsRequest", description = "Substitui todas as taxas da unidade")
    public record TermsRequest(
            @NotNull
                    @Schema(description = "Se as vendas parceladas caem de uma vez, e não uma parcela por mês")
                    Boolean anticipated,
            @NotNull @Size(max = 14) List<@Valid @NotNull Rate> rates) {}

    @Schema(name = "CardTerms")
    public record TermsResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean anticipated,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Rate> rates) {}

    @Schema(name = "CardReceivable")
    public record ReceivableResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) MovementType type,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "A conta, o agendamento ou o cliente, conforme o tipo")
                    UUID subjectId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PaymentMethod method,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int installment,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int installments,
            String authorizationCode,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant soldAt,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Antes da taxa e sem o que foi estornado. Negativo quando a operadora desconta")
                    BigDecimal amount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal refunded,
            @Schema(description = "Ausente quando a taxa não estava cadastrada no dia da venda") BigDecimal feePercent,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal fee,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "O que deve cair na conta")
                    BigDecimal net,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate dueOn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) CardReceivableStatus status,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean overdue) {}

    @Schema(name = "CardReceivablesSummary")
    public record SummaryResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal overdue,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "De hoje até daqui a 30 dias")
                    BigDecimal nextThirtyDays,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal total) {}

    @Schema(name = "SettleCardReceivablesRequest")
    public record SettlementRequest(
            @NotEmpty @Size(max = 200) List<@NotNull UUID> receivableIds,
            @NotNull @Schema(description = "Dia em que o dinheiro caiu na conta") LocalDate receivedOn,
            @NotNull
                    @DecimalMin("0")
                    @Digits(integer = 10, fraction = 2)
                    @Schema(description = "Valor que aparece no extrato")
                    BigDecimal receivedAmount,
            @Size(max = 300) @Schema(description = "Obrigatório quando o valor não é o esperado")
                    String differenceReason) {}

    @Schema(name = "ReverseCardSettlementRequest")
    public record ReversalRequest(@NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "CardSettlement")
    public record SettlementResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate receivedOn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Quantas parcelas foram conferidas")
                    int items,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal expectedAmount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal receivedAmount,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Positiva quando caiu mais do que o esperado")
                    BigDecimal difference,
            String differenceReason,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant settledAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String settledBy,
            Instant reversedAt,
            String reversedBy,
            String reversalReason) {}
}
