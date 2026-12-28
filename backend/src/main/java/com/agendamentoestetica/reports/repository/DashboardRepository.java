package com.agendamentoestetica.reports.repository;

import com.agendamentoestetica.reports.dto.DashboardDtos;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Consultas do painel. Só lê. */
@Repository
public class DashboardRepository {

    private static final String APPOINTMENTS = SqlFiles.read("dashboard/appointments.sql");
    private static final String SERVICES = SqlFiles.read("dashboard/services.sql");
    private static final String PROFESSIONALS = SqlFiles.read("dashboard/professionals.sql");
    private static final String PAYABLES = SqlFiles.read("dashboard/payables.sql");
    private static final String GOALS = SqlFiles.read("dashboard/goals.sql");

    private final JdbcClient jdbc;

    public DashboardRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** @param overdue de qualquer data, e não só do período */
    public record Payables(BigDecimal expenses, BigDecimal payable, BigDecimal overdue) {}

    public DashboardDtos.Appointments countAppointments(Map<String, ?> parameters) {
        return jdbc.sql(APPOINTMENTS)
                .params(parameters)
                .query(DashboardDtos.Appointments.class)
                .single();
    }

    public List<DashboardDtos.ServiceRank> findTopServices(Map<String, ?> parameters) {
        return jdbc.sql(SERVICES)
                .params(parameters)
                .query(DashboardDtos.ServiceRank.class)
                .list();
    }

    public List<DashboardDtos.ProfessionalRank> findTopProfessionals(Map<String, ?> parameters) {
        return jdbc.sql(PROFESSIONALS)
                .params(parameters)
                .query(DashboardDtos.ProfessionalRank.class)
                .list();
    }

    public Payables sumPayables(Map<String, ?> parameters) {
        return jdbc.sql(PAYABLES).params(parameters).query(Payables.class).single();
    }

    public List<DashboardDtos.GoalProgress> findGoals(Map<String, ?> parameters) {
        return jdbc.sql(GOALS)
                .params(parameters)
                .query((row, number) -> new DashboardDtos.GoalProgress(
                        row.getObject("professional_id", UUID.class),
                        row.getString("professional"),
                        row.getObject("unit_id", UUID.class),
                        row.getString("unit"),
                        progress(row.getBigDecimal("revenue"), row.getBigDecimal("revenue_goal")),
                        progress(row.getBigDecimal("appointments"), row.getBigDecimal("appointments_goal"))))
                .list();
    }

    /** Arredonda para baixo, para que 99,9% não pareça meta cumprida. */
    private static DashboardDtos.Progress progress(BigDecimal achieved, BigDecimal goal) {
        Integer percent = goal == null
                ? null
                : achieved.multiply(BigDecimal.valueOf(100))
                        .divide(goal, 0, RoundingMode.DOWN)
                        .intValue();
        return new DashboardDtos.Progress(achieved, goal, percent);
    }
}
