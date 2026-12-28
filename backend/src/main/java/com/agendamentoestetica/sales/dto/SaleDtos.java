package com.agendamentoestetica.sales.dto;

import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import com.agendamentoestetica.sales.enums.SaleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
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

public final class SaleDtos {

    private SaleDtos() {}

    @Schema(name = "ChangeDiscountsRequest", description = "Substitui todos os descontos da conta")
    public record DiscountRequest(
            @NotNull @Schema(description = "Versão lida antes da mudança") Long version,
            @NotNull @Size(max = 10) @Schema(description = "Serviços ausentes ficam sem desconto")
                    List<@Valid @NotNull ItemDiscount> discounts,
            @Size(max = 300) @Schema(description = "Obrigatório quando há desconto") String reason) {}

    @Schema(name = "ItemDiscount")
    public record ItemDiscount(
            @NotNull UUID itemId, @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal amount) {}

    @Schema(name = "RegisterPaymentRequest")
    public record PaymentRequest(
            @NotNull @Schema(description = "Gerado por quem envia. Repetir o mesmo pedido não registra em dobro")
                    UUID requestId,
            @NotNull PaymentMethod method,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
            @Min(1) @Max(12) @Schema(description = "Só no cartão de crédito. Ausente significa à vista")
                    Integer installments,
            @Size(max = 40)
                    @Schema(description = "Código do comprovante da maquininha ou do banco. Nunca o número do cartão")
                    String authorizationCode) {}

    @Schema(name = "RefundPaymentRequest")
    public record RefundRequest(
            @NotNull @Schema(description = "Gerado por quem envia. Repetir o mesmo pedido não estorna em dobro")
                    UUID requestId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
            @NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "SaleClient")
    public record ClientResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name) {}

    @Schema(name = "Sale")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ClientResponse client,
            @Schema(description = "Ausente na conta de um pacote") UUID appointmentId,
            @Schema(description = "Ausente na conta de um atendimento") UUID packageId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant openedAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) SaleStatus status,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Soma dos preços, sem os descontos")
                    BigDecimal subtotal,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal discount,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Valor das sessões não usadas de um pacote cancelado")
                    BigDecimal cancelled,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal total,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Já sem o que foi estornado")
                    BigDecimal paid,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "O que falta pagar")
                    BigDecimal balance,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}

    @Schema(name = "SaleItem")
    public record ItemResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String description,
            @Schema(description = "Ausente na conta de um pacote") String professionalName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal price,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal discount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal total) {}

    @Schema(name = "Refund")
    public record RefundResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String reason,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se virou crédito do cliente")
                    boolean credited,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant refundedAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String refundedBy) {}

    @Schema(name = "Payment")
    public record PaymentResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PaymentMethod method,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int installments,
            String authorizationCode,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant receivedAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String receivedBy,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Quanto ainda pode ser estornado")
                    BigDecimal refundable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<RefundResponse> refunds) {}

    @Schema(name = "SaleDetails")
    public record DetailsResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Response sale,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ItemResponse> items,
            String discountReason,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PaymentResponse> payments) {}
}
