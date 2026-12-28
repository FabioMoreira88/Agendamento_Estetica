package com.agendamentoestetica.reports.controller;

import com.agendamentoestetica.reports.dto.DashboardDtos;
import com.agendamentoestetica.reports.enums.DashboardInterval;
import com.agendamentoestetica.reports.service.DashboardService;
import com.agendamentoestetica.reports.service.ReportParameters;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade, então são conferidas em {@link DashboardService}. */
@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Painel gerencial")
public class DashboardController {

    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping
    @Operation(operationId = "getDashboard", summary = "Resumo de um período de até um ano")
    public DashboardDtos.Response get(
            @RequestParam(required = false) UUID unitId,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to,
            @RequestParam(required = false) UUID professionalId,
            @RequestParam(required = false) UUID serviceId,
            @RequestParam(defaultValue = "DAY") DashboardInterval interval) {
        return dashboard.get(new ReportParameters(unitId, from, to, null, professionalId, serviceId), interval);
    }

    @GetMapping("/goals")
    @Operation(operationId = "listGoals", summary = "Metas de um mês e quanto cada profissional cumpriu")
    public List<DashboardDtos.GoalProgress> listGoals(
            @RequestParam(required = false) UUID unitId,
            @RequestParam
                    @Pattern(regexp = "20\\d{2}-(0[1-9]|1[0-2])", message = "deve ser um mês como 2027-01")
                    String month) {
        return dashboard.listGoals(unitId, YearMonth.parse(month));
    }
}
