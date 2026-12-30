package com.agendamentoestetica.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class DashboardApiTests {

    private static final String[] ADMIN = {
        "ROLE_ADMIN",
        "appointment:read",
        "appointment:manage",
        "client:read",
        "client:manage",
        "professional:manage",
        "catalog:manage",
        "unit:manage",
        "sale:read",
        "payment:register",
        "commission:manage",
        "cash-flow:manage",
        "payable:manage",
        "package:sell",
        "package:manage",
        "stock:manage",
        "report:read"
    };
    private static final List<String> PERMISSIONS =
            List.of("report:read", "cash-flow:manage", "payable:manage", "commission:manage", "appointment:read");
    private static final String DASHBOARD = "/api/v1/dashboard";
    private static final String GOAL = "/api/v1/professionals/%s/goal";
    private static final String SALES = "/api/v1/sales";
    private static final String APPOINTMENTS = "/api/v1/appointments";
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    private static final YearMonth MONTH = YearMonth.from(TODAY);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String actorId;
    private String unit;
    private String category;
    private String facial;
    private String massage;
    private String ana;
    private String client;
    private int hour;

    /** Um facial de pacote (R$ 100 por 4) e uma massagem avulsa de 80,50, com 10 já pagos. Depois, uma falta. */
    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unit = createUnit();
        category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        facial = createService("Facial", "150", ", 'costs': {'commissionType': 'PERCENT', 'commissionValue': 40}");
        massage = createService("Massagem", "80.50", ", 'costs': {'estimatedCost': 8}");
        ana = createProfessional("EMPLOYEE");
        client = create("/api/v1/clients", "{'name': '=Clara', 'phone': '%s'}".formatted(phone()));
        String template = create(
                "/api/v1/package-templates",
                ("{'unitId': '%s', 'name': '%s', 'validityDays': 90, "
                                + "'items': [{'serviceId': '%s', 'sessions': 4, 'price': 100}]}")
                        .formatted(unit, unique("Pacote"), facial));
        send(
                        post("/api/v1/client-packages"),
                        "{'requestId': '%s', 'clientId': '%s', 'templateId': '%s'}"
                                .formatted(UUID.randomUUID(), client, template),
                        ADMIN)
                .andExpect(status().isCreated());
        String visit = book(facial, massage);
        arrive(visit);
        complete(visit);
        String sale = JsonPath.read(body(send(get(SALES).param("appointmentId", visit), ADMIN)), "$.items[0].id");
        send(
                        post(SALES + "/" + sale + "/payments"),
                        "{'requestId': '%s', 'method': 'PIX', 'amount': 10}".formatted(UUID.randomUUID()),
                        ADMIN)
                .andExpect(status().isCreated());
        changeStatus(book(massage), 0, "NO_SHOW").andExpect(status().isOk());
    }

    @Test
    void theDashboardMatchesTheReports() throws Exception {
        dashboard("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revenue.total").value(105.5))
                .andExpect(jsonPath("$.revenue.averageTicket").value(105.5))
                .andExpect(jsonPath("$.revenue.previous.to")
                        .value(TODAY.minusDays(1).toString()))
                .andExpect(jsonPath("$.revenue.previous.total").value(0))
                .andExpect(jsonPath("$.revenue.previous.changePercent").doesNotExist())
                .andExpect(jsonPath("$.revenue.points.length()").value(1))
                .andExpect(jsonPath("$.appointments.total").value(2))
                .andExpect(jsonPath("$.appointments.completed").value(1))
                .andExpect(jsonPath("$.appointments.noShow").value(1))
                .andExpect(jsonPath("$.services[0].id").value(massage))
                .andExpect(jsonPath("$.services[1].revenue").value(25.0))
                .andExpect(jsonPath("$.professionals[0].appointments").value(1))
                .andExpect(jsonPath("$.professionals[0].revenue").value(105.5))
                .andExpect(jsonPath("$.finances.received").value(10.0))
                .andExpect(jsonPath("$.finances.receivable").value(170.5));
    }

    @Test
    void theFiltersNarrowEverythingAndHideTheWholeUnit() throws Exception {
        dashboard("serviceId=" + facial)
                .andExpect(jsonPath("$.revenue.total").value(25.0))
                .andExpect(jsonPath("$.appointments.total").value(1))
                .andExpect(jsonPath("$.services.length()").value(1))
                .andExpect(jsonPath("$.professionals[0].revenue").value(25.0))
                .andExpect(jsonPath("$.finances").doesNotExist());
        dashboard("professionalId=" + createProfessional("EMPLOYEE"))
                .andExpect(jsonPath("$.revenue.total").value(0))
                .andExpect(jsonPath("$.revenue.averageTicket").doesNotExist())
                .andExpect(jsonPath("$.appointments.total").value(0))
                .andExpect(jsonPath("$.services.length()").value(0));
    }

    @Test
    void thePointsCoverThePeriodWithoutGaps() throws Exception {
        LocalDate from = TODAY.minusDays(20);
        LocalDate to = TODAY.plusDays(10);
        String query = "?unitId=%s&from=%s&to=%s&interval=".formatted(unit, from, to);
        send(get(DASHBOARD + query + "DAY"), ADMIN)
                .andExpect(jsonPath("$.revenue.points.length()").value(31))
                .andExpect(jsonPath("$.revenue.points[20].revenue").value(105.5))
                // Dos 31 dias, só 21 já passaram, e são comparados com os 21 anteriores.
                .andExpect(jsonPath("$.revenue.previous.from")
                        .value(from.minusDays(21).toString()));
        String weeks = body(send(get(DASHBOARD + query + "WEEK"), ADMIN));
        List<String> starts = JsonPath.read(weeks, "$.revenue.points[*].from");
        assertThat(starts.getFirst()).isEqualTo(from.toString());
        assertThat(starts.stream().skip(1).map(LocalDate::parse).map(LocalDate::getDayOfWeek))
                .containsOnly(DayOfWeek.MONDAY);
        assertThat(JsonPath.<String>read(weeks, "$.revenue.points[-1].to")).isEqualTo(to.toString());
        List<Number> revenue = JsonPath.read(weeks, "$.revenue.points[*].revenue");
        assertThat(revenue.stream().mapToDouble(Number::doubleValue).sum()).isEqualTo(105.5);
    }

    @Test
    void theComparisonUsesTheDaysBefore() throws Exception {
        jdbc.update("UPDATE sale SET created_at = created_at - interval '1 day' WHERE unit_id = ?::uuid", unit);
        dashboard("")
                .andExpect(jsonPath("$.revenue.total").value(25.0))
                .andExpect(jsonPath("$.revenue.previous.total").value(80.5))
                .andExpect(jsonPath("$.revenue.previous.changePercent").value(-68.9));
    }

    @Test
    void expensesShowWhatIsStillToPayAndWhatIsLate() throws Exception {
        String expense = create(
                "/api/v1/expense-categories", "{'name': '%s', 'kind': 'FIXED'}".formatted(unique("Aluguel")));
        for (LocalDate due : List.of(TODAY, TODAY.minusDays(3))) {
            create(
                    "/api/v1/payables",
                    "{'unitId': '%s', 'categoryId': '%s', 'description': 'Aluguel', 'amount': 200, 'dueOn': '%s'}"
                            .formatted(unit, expense, due));
        }
        dashboard("")
                .andExpect(jsonPath("$.finances.expenses").value(200.0))
                .andExpect(jsonPath("$.finances.payable").value(200.0))
                .andExpect(jsonPath("$.finances.overdue").value(200.0));
    }

    @Test
    void aGoalLastsUntilTheNextOne() throws Exception {
        goals(MONTH)
                .andExpect(jsonPath("$[0].professionalId").value(ana))
                .andExpect(jsonPath("$[0].revenue.achieved").value(105.5))
                .andExpect(jsonPath("$[0].revenue.goal").doesNotExist())
                .andExpect(jsonPath("$[0].revenue.percent").doesNotExist());
        changeGoal(MONTH, "'revenue': 106, 'appointments': 1").andExpect(status().isNoContent());
        changeGoal(MONTH.plusMonths(2), "'revenue': 200").andExpect(status().isNoContent());
        changeGoal(MONTH.plusMonths(3), "").andExpect(status().isNoContent());
        goals(MONTH)
                .andExpect(jsonPath("$[0].revenue.goal").value(106.0))
                // 99,5% ainda não é a meta.
                .andExpect(jsonPath("$[0].revenue.percent").value(99))
                .andExpect(jsonPath("$[0].appointments.percent").value(100));
        goals(MONTH.plusMonths(1)).andExpect(jsonPath("$[0].revenue.goal").value(106.0));
        goals(MONTH.plusMonths(2))
                .andExpect(jsonPath("$[0].revenue.goal").value(200.0))
                .andExpect(jsonPath("$[0].appointments.goal").doesNotExist());
        goals(MONTH.plusMonths(3)).andExpect(jsonPath("$[0].revenue.goal").doesNotExist());
        goals(MONTH.minusMonths(1)).andExpect(jsonPath("$[0].revenue.goal").doesNotExist());

        changeGoal(MONTH, "'revenue': 106.00, 'appointments': 1").andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject(
                        """
                        SELECT count(*) FROM audit_log
                        WHERE action = 'professional.goal_changed' AND unit_id = ?::uuid""",
                        Integer.class,
                        unit))
                .isEqualTo(3);
    }

    @Test
    void goalsOfThePastAndInvalidOnesAreRefused() throws Exception {
        changeGoal(MONTH.minusMonths(1), "'revenue': 100").andExpect(status().isBadRequest());
        changeGoal(MONTH, "'revenue': 0").andExpect(status().isBadRequest());
        String other = createUnit();
        String request = "{'unitId': '%s', 'month': '%s', 'revenue': 100}".formatted(other, MONTH);
        send(put(GOAL.formatted(ana)), request, ADMIN).andExpect(status().isBadRequest());
        request = "{'unitId': '%s', 'month': '%s', 'revenue': 100}".formatted(unit, MONTH);
        send(put(GOAL.formatted(ana)), request, new String[] {"professional:read"}).andExpect(status().isForbidden());
        send(put(GOAL.formatted(ana)), request, new String[] {"professional:manage@" + other})
                .andExpect(status().isNotFound());
    }

    @Test
    void theDashboardAsksForEveryPermission() throws Exception {
        String query = "?from=%s&to=%s".formatted(TODAY, TODAY);
        send(get(DASHBOARD + query), "report:read", "appointment:read").andExpect(status().isForbidden());
        String createdUnit = createUnit();
        String[] elsewhere = PERMISSIONS.stream()
                .map(permission -> permission + "@" + createdUnit)
                .toArray(String[]::new);
        send(get(DASHBOARD + query), elsewhere)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revenue.total").value(0));
        send(get(DASHBOARD + query + "&unitId=" + unit), elsewhere).andExpect(status().isNotFound());
        send(get(DASHBOARD + "/goals?month=" + MONTH), elsewhere)
                .andExpect(jsonPath("$.length()").value(0));
    }

    private ResultActions dashboard(String filters) throws Exception {
        return send(get(DASHBOARD + "?unitId=%s&from=%s&to=%s&%s".formatted(unit, TODAY, TODAY, filters)), ADMIN);
    }

    private ResultActions goals(YearMonth month) throws Exception {
        return send(get(DASHBOARD + "/goals").param("unitId", unit).param("month", month.toString()), ADMIN)
                .andExpect(status().isOk());
    }

    private ResultActions changeGoal(YearMonth month, String values) throws Exception {
        String json = "{'unitId': '%s', 'month': '%s'%s}"
                .formatted(unit, month, values.isEmpty() ? "" : ", " + values);
        return send(put(GOAL.formatted(ana)), json, ADMIN);
    }

    private static String phone() {
        return "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
    }

    private String createProfessional(String bond) throws Exception {
        String id = create(
                "/api/v1/professionals",
                "{'name': 'Ana', 'bond': '%s', 'unitIds': ['%s'], 'serviceIds': ['%s', '%s']}"
                        .formatted(bond, unit, facial, massage));
        send(put("/api/v1/professionals/" + id + "/schedule"), """
                {'version': 0, 'unitId': '%s', 'periods': [
                    {'day': '%s', 'startsAt': '00:00', 'endsAt': '23:59'}]}"""
                        .formatted(unit, TODAY.getDayOfWeek()), ADMIN)
                .andExpect(status().isOk());
        return id;
    }

    private String book(String... services) throws Exception {
        String items = Arrays.stream(services)
                .map(service -> "{'serviceId': '%s', 'professionalId': '%s'}".formatted(service, ana))
                .collect(Collectors.joining(", "));
        return create(
                APPOINTMENTS,
                "{'unitId': '%s', 'clientId': '%s', 'startsAt': '%sT%02d:00', 'items': [%s]}"
                        .formatted(unit, client, TODAY, hour++, items));
    }

    private void arrive(String appointment) throws Exception {
        changeStatus(appointment, 0, "IN_PROGRESS").andExpect(status().isOk());
    }

    private void complete(String appointment) throws Exception {
        changeStatus(appointment, 1, "COMPLETED").andExpect(status().isOk());
    }

    private ResultActions changeStatus(String appointment, int version, String status) throws Exception {
        return send(
                put(APPOINTMENTS + "/" + appointment + "/status"),
                "{'version': %d, 'status': '%s'}".formatted(version, status),
                ADMIN);
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private String createUnit() throws Exception {
        return create(
                "/api/v1/units", "{'name': '%s', 'timeZone': 'America/Sao_Paulo'}".formatted(unique("Unidade")));
    }

    private String createService(String name, String price, String more) throws Exception {
        return create(
                "/api/v1/services",
                "{'name': '%s', 'categoryId': '%s', 'durationMinutes': 30, 'price': %s%s}"
                        .formatted(unique(name), category, price, more));
    }

    private static String unique(String prefix) {
        return prefix + " " + UUID.randomUUID();
    }

    private String create(String path, String json) throws Exception {
        String response = send(post(path), json, ADMIN)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json, String[] authorities)
            throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(json.replace('\'', '"')), authorities);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String... authorities) throws Exception {
        return mvc.perform(request.with(user(actorId)
                .authorities(Arrays.stream(authorities)
                        .map(SimpleGrantedAuthority::new)
                        .toList())));
    }
}
