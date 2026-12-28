package com.agendamentoestetica.reports.dto;

import com.agendamentoestetica.reports.enums.DashboardInterval;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class DashboardDtos {

    private DashboardDtos() {}

    @Schema(name = "Dashboard")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Revenue revenue,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Appointments appointments,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Os cinco mais realizados")
                    List<ServiceRank> services,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Os cinco com maior faturamento")
                    List<ProfessionalRank> professionals,
            @Schema(description = "Ausente com filtro de profissional ou serviço, porque é da unidade inteira")
                    Finances finances) {}

    @Schema(name = "DashboardRevenue")
    public record Revenue(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "O mesmo do relatório de faturamento")
                    BigDecimal total,
            @Schema(description = "Faturamento por atendimento, sem sinais retidos. Ausente sem atendimentos")
                    BigDecimal averageTicket,
            @Schema(description = "Ausente se o período ainda não começou")
                    Comparison previous,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) DashboardInterval interval,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Um por intervalo, com zero nos vazios")
                    List<Point> points) {}

    @Schema(
            name = "DashboardComparison",
            description = "Os dias logo antes do período, na mesma quantidade dos que já passaram dele")
    public record Comparison(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate from,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate to,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal total,
            @Schema(description = "Variação em relação a ele. Ausente se ele foi zero") BigDecimal changePercent) {}

    @Schema(name = "DashboardPoint")
    public record Point(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate from,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate to,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal revenue) {}

    @Schema(name = "DashboardAppointments", description = "Pela data marcada")
    public record Appointments(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long total,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long pending,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long confirmed,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long inProgress,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long completed,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long cancelled,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long noShow) {}

    @Schema(name = "DashboardService")
    public record ServiceRank(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long quantity,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal revenue) {}

    @Schema(name = "DashboardProfessional")
    public record ProfessionalRank(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long appointments,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal revenue) {}

    @Schema(name = "DashboardFinances")
    public record Finances(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Dinheiro que entrou no período")
                    BigDecimal received,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Dinheiro que saiu no período")
                    BigDecimal paid,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Contas que vencem no período")
                    BigDecimal expenses,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Parte das despesas ainda não paga")
                    BigDecimal payable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Venceu até ontem sem pagamento")
                    BigDecimal overdue,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "O que falta receber hoje, sem período")
                    BigDecimal receivable) {}

    @Schema(name = "GoalProgress")
    public record GoalProgress(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID professionalId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String professional,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID unitId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String unit,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Progress revenue,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Progress appointments) {}

    @Schema(name = "GoalMeasure")
    public record Progress(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) BigDecimal achieved,
            @Schema(description = "Ausente se não há meta") BigDecimal goal,
            @Schema(description = "Quanto da meta foi cumprido, sem arredondar para cima") Integer percent) {}
}
