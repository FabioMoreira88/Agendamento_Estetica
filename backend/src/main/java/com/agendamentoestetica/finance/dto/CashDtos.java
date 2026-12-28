package com.agendamentoestetica.finance.dto;

import com.agendamentoestetica.finance.enums.ManualMovementType;
import com.agendamentoestetica.finance.enums.MovementType;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CashDtos {

    private CashDtos() {}

    @Schema(name = "OpenCashRequest")
    public record OpenRequest(
            @NotNull UUID unitId,
            @NotNull
                    @DecimalMin("0")
                    @Digits(integer = 10, fraction = 2)
                    @Schema(description = "Troco que já está no caixa")
                    BigDecimal openingAmount) {}

    @Schema(name = "CashMovementRequest")
    public record MovementRequest(
            @NotNull @Schema(description = "Gerado por quem envia. Repetir o mesmo pedido não registra em dobro")
                    UUID requestId,
            @NotNull @Schema(description = "SUPPLY coloca dinheiro no caixa e WITHDRAWAL retira") ManualMovementType type,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
            @NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "CloseCashRequest")
    public record CloseRequest(
            @NotNull
                    @DecimalMin("0")
                    @Digits(integer = 10, fraction = 2)
                    @Schema(description = "Dinheiro contado, com o troco")
                    BigDecimal countedAmount) {}

    @Schema(name = "JustifyCashDifferenceRequest")
    public record JustificationRequest(@NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "CashSession")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean open,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal openingAmount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant openedAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String openedBy,
            Instant closedAt,
            String closedBy,
            BigDecimal countedAmount,
            @Schema(description = "Ausente com o caixa aberto, para não influenciar a contagem")
                    BigDecimal expectedAmount,
            @Schema(description = "Positiva quando sobrou dinheiro e negativa quando faltou") BigDecimal difference,
            String differenceReason,
            String justifiedBy,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Se há diferença sem justificativa, o que impede abrir o próximo caixa")
                    boolean needsJustification) {}

    @Schema(name = "CashMethodTotal")
    public record MethodTotal(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PaymentMethod method,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal received,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal returned,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Recebido menos devolvido")
                    BigDecimal net) {}

    @Schema(name = "CashSummary")
    public record Summary(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<MethodTotal> methods,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal supplied,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal withdrawn) {}

    @Schema(name = "CashMovement")
    public record MovementResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) MovementType type,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PaymentMethod method,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Negativo quando sai")
                    BigDecimal amount,
            @Schema(description = "A conta, o agendamento ou o cliente, conforme o tipo") UUID subjectId,
            String reason,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant occurredAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String actorName) {}

    @Schema(name = "CashSessionDetails")
    public record DetailsResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Response session,
            @Schema(description = "Ausente com o caixa aberto") Summary summary,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Do mais novo para o mais antigo. Com o caixa aberto, só sangrias e suprimentos")
                    List<MovementResponse> movements) {}
}
