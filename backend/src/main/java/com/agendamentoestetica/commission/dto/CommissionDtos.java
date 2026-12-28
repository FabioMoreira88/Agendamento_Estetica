package com.agendamentoestetica.commission.dto;

import com.agendamentoestetica.catalog.enums.CommissionType;
import com.agendamentoestetica.commission.enums.CommissionSource;
import com.agendamentoestetica.commission.enums.CommissionStatus;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.enums.ProfessionalBond;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class CommissionDtos {

    private CommissionDtos() {}

    @Schema(name = "NamedReference")
    public record Reference(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name) {}

    /** Usado no pedido e na resposta. */
    @Schema(name = "CommissionCampaign", description = "Vence as demais regras entre as duas datas, inclusive")
    public record Campaign(
            @NotBlank @Size(max = 120) String name, @NotNull LocalDate startsOn, @NotNull LocalDate endsOn) {}

    @Schema(
            name = "CreateCommissionRuleRequest",
            description = "Sem campanha, informe só o profissional, o profissional e o serviço ou só a categoria. "
                    + "A comissão de um serviço sozinho fica no cadastro dele")
    public record CreateRuleRequest(
            @Schema(description = "Ausente quando vale em todas as unidades") UUID unitId,
            @Valid Campaign campaign,
            UUID professionalId,
            UUID serviceId,
            UUID categoryId,
            @NotNull CommissionType type,
            @NotNull
                    @DecimalMin("0")
                    @Digits(integer = 10, fraction = 2)
                    @Schema(description = "Zero quando não há comissão")
                    BigDecimal value) {}

    @Schema(name = "UpdateCommissionRuleRequest", description = "Vale para os próximos atendimentos concluídos")
    public record UpdateRuleRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @Valid @Schema(description = "Obrigatória quando a regra é de campanha") Campaign campaign,
            @NotNull CommissionType type,
            @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal value) {}

    @Schema(name = "CommissionRule")
    public record RuleResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) CommissionSource source,
            @Schema(description = "Ausente quando vale em todas as unidades") UnitSummary unit,
            Campaign campaign,
            Reference professional,
            Reference service,
            Reference category,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) CommissionType type,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal value,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean editable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version) {}

    @Schema(name = "Commission")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Reference professional,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID appointmentId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String service,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate performedOn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ProfessionalBond bond,
            @Schema(description = "Ausente quando nenhuma regra valia no dia") CommissionSource source,
            String campaign,
            CommissionType type,
            BigDecimal value,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Preço do serviço, já com desconto")
                    BigDecimal base,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Já pago ao profissional")
                    BigDecimal paidOut,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Negativo quando será descontado")
                    BigDecimal payable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Depende de o cliente pagar")
                    BigDecimal waiting,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) CommissionStatus status) {}

    @Schema(name = "CommissionTotals")
    public record TotalsResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Reference professional,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal payable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal waiting,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Serviços concluídos sem regra")
                    long withoutRule) {}

    @Schema(name = "ApplyCommissionRulesRequest")
    public record ApplyRulesRequest(@NotNull UUID unitId) {}

    @Schema(name = "AppliedCommissionRules")
    public record ApplyRulesResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Comissões que ganharam uma regra")
                    int applied,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Comissões que continuam sem regra")
                    int remaining) {}

    @Schema(name = "CreateCommissionPayoutRequest")
    public record PayoutRequest(
            @NotNull UUID unitId,
            @NotNull UUID professionalId,
            @NotNull @Schema(description = "Inclui tudo o que está a pagar até este dia de atendimento") LocalDate until,
            @NotNull LocalDate paidOn,
            @NotNull
                    @DecimalMin("0.01")
                    @Digits(integer = 10, fraction = 2)
                    @Schema(description = "Total mostrado na tela. O pagamento é recusado se ele tiver mudado")
                    BigDecimal expectedAmount,
            @Size(max = 300) String note) {}

    @Schema(name = "ReverseCommissionPayoutRequest")
    public record ReversalRequest(@NotBlank @Size(max = 300) String reason) {}

    @Schema(name = "CommissionPayout")
    public record PayoutResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UnitSummary unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Reference professional,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate until,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate paidOn,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal amount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Quantas comissões entraram") int items,
            String note,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String createdBy,
            Instant reversedAt,
            String reversedBy,
            String reversalReason) {}

    @Schema(name = "CommissionPayoutItem")
    public record PayoutItemResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID appointmentId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String service,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate performedOn,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Negativo quando descontou um valor devolvido ao cliente")
                    BigDecimal amount) {}

    @Schema(name = "CommissionPayoutDetails")
    public record PayoutDetailsResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PayoutResponse payout,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PayoutItemResponse> items) {}
}
