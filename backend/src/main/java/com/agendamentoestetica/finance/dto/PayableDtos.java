package com.agendamentoestetica.finance.dto;

import com.agendamentoestetica.finance.enums.PayableMethod;
import com.agendamentoestetica.finance.enums.PayableStatus;
import com.agendamentoestetica.organization.UnitSummary;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class PayableDtos {

    private PayableDtos() {}

    /** Mês como 2027-01. */
    private static final String MONTH = "\\d{4}-(0[1-9]|1[0-2])";

    @Schema(name = "CreatePayableRequest")
    public record CreateRequest(
            @NotNull UUID unitId,
            @NotNull UUID categoryId,
            UUID supplierId,
            @NotBlank @Size(max = 120) String description,
            @Size(max = 500) String notes,
            @NotNull
                    @DecimalMin("0.01")
                    @Digits(integer = 10, fraction = 2)
                    @Schema(description = "Valor de cada conta, quando ela se repete")
                    BigDecimal amount,
            @NotNull @Schema(description = "Primeiro vencimento") LocalDate dueOn,
            @Pattern(regexp = MONTH, message = "deve ser um mês como 2027-01")
                    @Schema(description = "Mês a que a despesa pertence. Sem ele, vale o do vencimento")
                    String referenceMonth,
            @Min(1) @Max(60) @Schema(description = "Quantas contas criar, uma por mês. Sem ele, uma só")
                    Integer months) {}

    @Schema(name = "UpdatePayableRequest", description = "Substitui todos os campos de uma conta em aberto")
    public record UpdateRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @NotNull UUID categoryId,
            UUID supplierId,
            @NotBlank @Size(max = 120) String description,
            @Size(max = 500) String notes,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
            @NotNull LocalDate dueOn,
            @NotNull @Pattern(regexp = MONTH, message = "deve ser um mês como 2027-01") String referenceMonth) {}

    @Schema(name = "PayPayableRequest")
    public record PaymentRequest(
            @NotNull PayableMethod method,
            @NotNull
                    @DecimalMin("0.01")
                    @Digits(integer = 10, fraction = 2)
                    @Schema(description = "O que foi pago, já com juros ou desconto")
                    BigDecimal amount,
            @NotNull LocalDate paidOn) {}

    @Schema(name = "ReversePayablePaymentRequest")
    public record ReversalRequest(@NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "CancelPayableRequest")
    public record CancellationRequest(
            @NotBlank @Size(max = 300) String reason,
            @NotNull @Schema(description = "Se cancela também as próximas, criadas junto com esta")
                    Boolean includeFollowing) {}

    @Schema(name = "PayableSupplier")
    public record SupplierReference(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name) {}

    @Schema(name = "PayablePayment")
    public record PaymentResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PayableMethod method,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate paidOn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String createdBy,
            Instant reversedAt,
            String reversedBy,
            String reversalReason) {}

    @Schema(name = "Payable")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ExpenseCategoryDtos.Response category,
            SupplierReference supplier,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String description,
            String notes,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate dueOn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "2027-01") String referenceMonth,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Posição entre as contas criadas juntas")
                    int position,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Quantas contas foram criadas juntas")
                    int months,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PayableStatus status,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean overdue,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Inclui os pagamentos desfeitos")
                    List<PaymentResponse> payments,
            String cancellationReason,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}

    @Schema(name = "PayablesSummary")
    public record SummaryResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal overdue,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "De hoje até daqui a 7 dias")
                    BigDecimal nextSevenDays,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "De hoje até daqui a 30 dias")
                    BigDecimal nextThirtyDays) {}
}
