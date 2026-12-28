package com.agendamentoestetica.reports.service;

import com.agendamentoestetica.finance.CashFlowLedger;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.reports.dto.DashboardDtos;
import com.agendamentoestetica.reports.enums.DashboardInterval;
import com.agendamentoestetica.reports.enums.ReportType;
import com.agendamentoestetica.reports.repository.DashboardRepository;
import com.agendamentoestetica.reports.repository.ReportQueries;
import com.agendamentoestetica.reports.repository.ReportRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Painel gerencial. O faturamento e o que falta receber saem das mesmas consultas dos relatórios. */
@Service
public class DashboardService {

    /** O painel junta dados de várias telas, então pede as permissões de todas. */
    private static final List<String> PERMISSIONS = List.of(
            "report:read", "cash-flow:manage", "payable:manage", "commission:manage", "appointment:read");

    private final DashboardRepository dashboard;
    private final ReportRepository reports;
    private final CashFlowLedger cashFlow;
    private final UnitDirectory units;

    public DashboardService(
            DashboardRepository dashboard, ReportRepository reports, CashFlowLedger cashFlow, UnitDirectory units) {
        this.dashboard = dashboard;
        this.reports = reports;
        this.cashFlow = cashFlow;
        this.units = units;
    }

    @Transactional(readOnly = true)
    public DashboardDtos.Response get(ReportParameters parameters, DashboardInterval interval) {
        parameters.requirePeriod();
        List<UnitSummary> visible = visibleUnits(parameters.unitId());
        Map<String, Object> values = parameters.toMap(visible);
        boolean wholeUnit = parameters.professionalId() == null && parameters.serviceId() == null;
        return new DashboardDtos.Response(
                revenue(parameters, visible, interval),
                dashboard.countAppointments(values),
                dashboard.findTopServices(values),
                dashboard.findTopProfessionals(values),
                wholeUnit ? finances(parameters, visible) : null);
    }

    @Transactional(readOnly = true)
    public List<DashboardDtos.GoalProgress> listGoals(UUID unitId, YearMonth month) {
        Map<String, Object> values = new HashMap<>();
        values.put("units", visibleUnits(unitId).stream().map(UnitSummary::id).toList());
        values.put("from", month.atDay(1));
        values.put("to", month.atEndOfMonth());
        return dashboard.findGoals(values);
    }

    private List<UnitSummary> visibleUnits(UUID unitId) {
        PERMISSIONS.forEach(CurrentUser::requireScope);
        List<UnitSummary> visible = units.findAll().stream()
                .filter(unit -> (unitId == null || unitId.equals(unit.id()))
                        && PERMISSIONS.stream()
                                .allMatch(permission ->
                                        CurrentUser.scopeOf(permission).includes(unit.id())))
                .toList();
        if (visible.isEmpty()) {
            throw ApiException.notFound("Unidade não encontrada.");
        }
        return visible;
    }

    private DashboardDtos.Revenue revenue(
            ReportParameters parameters, List<UnitSummary> visible, DashboardInterval interval) {
        List<Day> days = findDays(parameters, visible);
        BigDecimal kept = BigDecimal.ZERO;
        BigDecimal visits = BigDecimal.ZERO;
        for (Day day : days) {
            kept = kept.add(day.kept());
            visits = visits.add(day.visits());
        }
        BigDecimal total = sum(days);
        return new DashboardDtos.Revenue(
                total,
                visits.signum() == 0 ? null : total.subtract(kept).divide(visits, 2, RoundingMode.HALF_UP),
                compare(parameters, visible, days),
                interval,
                points(parameters, days, interval));
    }

    /**
     * Compara com a mesma quantidade de dias logo antes. Em um período que ainda não acabou, só contam os dias até
     * hoje, para não comparar um mês pela metade com um inteiro.
     */
    private DashboardDtos.Comparison compare(
            ReportParameters parameters, List<UnitSummary> visible, List<Day> days) {
        LocalDate today = LocalDate.now(ZoneId.of(visible.getFirst().timeZone()));
        LocalDate until = parameters.to().isAfter(today) ? today : parameters.to();
        if (parameters.from().isAfter(until)) {
            return null;
        }
        LocalDate to = parameters.from().minusDays(1);
        LocalDate from = to.minusDays(ChronoUnit.DAYS.between(parameters.from(), until));
        BigDecimal before = sum(findDays(parameters.withPeriod(from, to), visible));
        BigDecimal now = sum(days.stream().filter(day -> !day.day().isAfter(until)).toList());
        return new DashboardDtos.Comparison(
                from,
                to,
                before,
                before.signum() == 0
                        ? null
                        : now.subtract(before)
                                .multiply(BigDecimal.valueOf(100))
                                .divide(before, 1, RoundingMode.HALF_UP));
    }

    private static List<DashboardDtos.Point> points(
            ReportParameters parameters, List<Day> days, DashboardInterval interval) {
        Map<LocalDate, BigDecimal> sums = new HashMap<>();
        days.forEach(day -> sums.merge(interval.startOf(day.day()), day.revenue(), BigDecimal::add));
        List<DashboardDtos.Point> points = new ArrayList<>();
        for (LocalDate start = interval.startOf(parameters.from());
                !start.isAfter(parameters.to());
                start = interval.next(start)) {
            LocalDate end = interval.next(start).minusDays(1);
            points.add(new DashboardDtos.Point(
                    start.isBefore(parameters.from()) ? parameters.from() : start,
                    end.isAfter(parameters.to()) ? parameters.to() : end,
                    sums.getOrDefault(start, BigDecimal.ZERO)));
        }
        return points;
    }

    /** Uma linha do relatório de faturamento. */
    private record Day(LocalDate day, BigDecimal visits, BigDecimal kept, BigDecimal revenue) {}

    private List<Day> findDays(ReportParameters parameters, List<UnitSummary> visible) {
        return reports
                .find(ReportQueries.of(ReportType.REVENUE), parameters.toMap(visible), Integer.MAX_VALUE)
                .stream()
                .map(row -> new Day(
                        (LocalDate) row.get(0),
                        (BigDecimal) row.get(2),
                        (BigDecimal) row.get(5),
                        (BigDecimal) row.get(7)))
                .toList();
    }

    private static BigDecimal sum(List<Day> days) {
        return days.stream().map(Day::revenue).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private DashboardDtos.Finances finances(ReportParameters parameters, List<UnitSummary> visible) {
        BigDecimal received = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        for (UnitSummary unit : visible) {
            for (CashFlowLedger.Day day : cashFlow.findDays(unit.id(), parameters.from(), parameters.to())) {
                received = received.add(day.received());
                paid = paid.add(day.paid());
            }
        }
        Map<String, Object> values = parameters.toMap(visible);
        DashboardRepository.Payables payables = dashboard.sumPayables(values);
        return new DashboardDtos.Finances(
                received,
                paid,
                payables.expenses(),
                payables.payable(),
                payables.overdue(),
                reports.sumReceivables(values));
    }
}
