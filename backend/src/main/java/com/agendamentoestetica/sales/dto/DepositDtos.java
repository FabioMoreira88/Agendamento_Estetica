package com.agendamentoestetica.sales.dto;

import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.enums.CreditEntryType;
import com.agendamentoestetica.sales.enums.DepositStatus;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DepositDtos {

    private DepositDtos() {}

    @Schema(name = "RegisterDepositRequest")
    public record RegisterRequest(
            @NotNull UUID appointmentId,
            @NotNull @Schema(description = "Gerado por quem envia. Repetir o mesmo pedido não registra em dobro")
                    UUID requestId,
            @NotNull PaymentMethod method,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
            @Min(1) @Max(12) @Schema(description = "Só no cartão de crédito. Ausente significa à vista")
                    Integer installments,
            @Size(max = 40)
                    @Schema(description = "Código do comprovante da maquininha ou do banco. Nunca o número do cartão")
                    String authorizationCode) {}

    @Schema(name = "CreditDepositRequest")
    public record CreditRequest(@NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "Deposit")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PaymentMethod method,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int installments,
            String authorizationCode,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant receivedAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String receivedBy,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) DepositStatus status,
            String settleReason,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Até quando o cliente pode cancelar sem perder o sinal")
                    Instant cancellableUntil,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se esse prazo ainda não passou")
                    boolean cancellable) {}

    @Schema(name = "DepositPolicy")
    public record PolicyResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Antecedência, em horas, para cancelar sem perder o sinal")
                    int noticeHours) {}

    @Schema(name = "ChangeDepositPolicyRequest")
    public record PolicyRequest(@NotNull @Min(0) @Max(720) Integer noticeHours) {}

    @Schema(name = "PayOutCreditRequest")
    public record PayoutRequest(
            @NotNull @Schema(description = "Gerado por quem envia. Repetir o mesmo pedido não devolve em dobro")
                    UUID requestId,
            @NotNull @Schema(description = "Unidade de onde sai o dinheiro") UUID unitId,
            @NotNull PaymentMethod method,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
            @NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "ClientCreditEntry")
    public record CreditEntryResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) CreditEntryType type,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Negativo quando o crédito sai")
                    BigDecimal amount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            PaymentMethod method,
            String reason,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant occurredAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String actorName) {}

    @Schema(name = "ClientCredit")
    public record CreditResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Vale em todas as unidades")
                    BigDecimal balance,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Do mais novo para o mais antigo")
                    List<CreditEntryResponse> entries) {}
}
