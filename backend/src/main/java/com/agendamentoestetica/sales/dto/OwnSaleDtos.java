package com.agendamentoestetica.sales.dto;

import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import com.agendamentoestetica.sales.enums.SaleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** As contas como o cliente as vê, sem motivos de desconto, códigos nem nomes da equipe. */
public final class OwnSaleDtos {

    private OwnSaleDtos() {}

    @Schema(name = "OwnPayment")
    public record PaymentResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PaymentMethod method,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int installments,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal refunded,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant receivedAt) {}

    @Schema(name = "OwnSale")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(description = "Ausente na conta de um pacote") UUID appointmentId,
            @Schema(description = "Ausente na conta de um atendimento") UUID packageId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant openedAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) SaleStatus status,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> items,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal discount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal total,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal paid,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "O que falta pagar")
                    BigDecimal balance,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PaymentResponse> payments) {}

    @Schema(name = "OwnDeposit")
    public record DepositResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID appointmentId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant receivedAt) {}

    @Schema(name = "OwnBalance")
    public record BalanceResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Soma do que falta pagar")
                    BigDecimal due,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Crédito para os próximos atendimentos")
                    BigDecimal credit,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Sinais guardados para horários marcados")
                    List<DepositResponse> deposits) {}
}
