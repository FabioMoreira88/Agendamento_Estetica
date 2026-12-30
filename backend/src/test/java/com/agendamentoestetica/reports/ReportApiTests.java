package com.agendamentoestetica.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.agendamentoestetica.reports.enums.ReportType;
import com.jayway.jsonpath.JsonPath;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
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
class ReportApiTests {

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
    private static final String REPORTS = "/api/v1/reports";
    private static final String SALES = "/api/v1/sales";
    private static final String APPOINTMENTS = "/api/v1/appointments";
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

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
    void everyReportOpensAndExports() throws Exception {
        List<String> types = JsonPath.read(body(send(get(REPORTS), ADMIN)), "$[*].type");
        assertThat(types).hasSize(ReportType.values().length);
        for (String type : types) {
            boolean dated = !List.of("RECEIVABLES", "STOCK").contains(type);
            MockHttpServletRequestBuilder open = get(REPORTS + "/" + type).param("unitId", unit);
            MockHttpServletRequestBuilder file = get(REPORTS + "/" + type + "/file").param("unitId", unit);
            if (dated) {
                open.param("from", TODAY.toString()).param("to", TODAY.toString());
                file.param("from", TODAY.toString()).param("to", TODAY.toString());
            }
            send(open, ADMIN).andExpect(status().isOk()).andExpect(jsonPath("$.type").value(type));
            byte[] pdf = send(file.param("format", "PDF"), ADMIN)
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsByteArray();
            assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        }
    }

    @Test
    void revenueMatchesTheIndicators() throws Exception {
        Object netRevenue = JsonPath.read(body(indicators()), "$.netRevenue");
        report("REVENUE", "")
                .andExpect(jsonPath("$.rows.length()").value(1))
                .andExpect(jsonPath("$.rows[0][2]").value(1))
                .andExpect(jsonPath("$.rows[0][3]").value(80.5))
                .andExpect(jsonPath("$.rows[0][4]").value(25.0))
                .andExpect(jsonPath("$.totals[0]").doesNotExist())
                .andExpect(jsonPath("$.totals[7]").value(105.5))
                .andExpect(jsonPath("$.totals[7]").value(netRevenue));
        report("REVENUE", "serviceId=" + facial).andExpect(jsonPath("$.totals[7]").value(25.0));
        report("REVENUE", "professionalId=" + ana + "&serviceId=" + massage)
                .andExpect(jsonPath("$.totals[7]").value(80.5));
    }

    @Test
    void profitSubtractsTheCommissionAndTheProducts() throws Exception {
        // O facial: 25 menos 40% de comissão. A massagem não tem comissão e usa o custo estimado, de 8.
        report("SERVICE_PROFIT", "")
                .andExpect(jsonPath("$.rows[0][0]", containsString("Massagem")))
                .andExpect(jsonPath("$.rows[0][4]").value(8.0))
                .andExpect(jsonPath("$.rows[0][5]").value(72.5))
                .andExpect(jsonPath("$.rows[1][3]").value(10.0))
                .andExpect(jsonPath("$.rows[1][5]").value(15.0))
                .andExpect(jsonPath("$.rows[1][6]").value(60.0));
    }

    @Test
    void withoutCommissionsTheirReportAndTheirEmptyColumnsAreHidden() throws Exception {
        try {
            enableCommissions(false);
            assertThat(JsonPath.<List<String>>read(body(send(get(REPORTS), ADMIN)), "$[*].type"))
                    .hasSize(ReportType.values().length - 1)
                    .doesNotContain("COMMISSIONS");
            report("SERVICE_PROFIT", "serviceId=" + massage)
                    .andExpect(jsonPath("$.columns.length()").value(6))
                    .andExpect(jsonPath("$.columns[3].label").value("Produtos"))
                    .andExpect(jsonPath("$.rows[0][3]").value(8.0))
                    .andExpect(jsonPath("$.totals[4]").value(72.5));
            // O facial gerou comissão antes de desligar, então a coluna explica o resultado.
            report("SERVICE_PROFIT", "").andExpect(jsonPath("$.columns[3].label").value("Comissões"));
            export("SERVICE_PROFIT", "XLSX").andExpect(status().isOk());
        } finally {
            enableCommissions(true);
        }
    }

    private void enableCommissions(boolean enabled) throws Exception {
        send(put("/api/v1/company-settings"), "{'commissionsEnabled': %s}".formatted(enabled), ADMIN)
                .andExpect(status().isOk());
    }

    @Test
    void listsShowTheVisitTheAbsenceAndTheDebt() throws Exception {
        report("SERVICES_PERFORMED", "").andExpect(jsonPath("$.totalItems").value(2));
        report("APPOINTMENTS", "clientId=" + client).andExpect(jsonPath("$.totalItems").value(2));
        report("APPOINTMENTS", "serviceId=" + facial)
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.rows[0][5]").value("Concluído"));
        report("NO_SHOWS", "").andExpect(jsonPath("$.totalItems").value(1));
        report("CANCELLATIONS", "").andExpect(jsonPath("$.totalItems").value(0));
        report("PAYMENTS", "").andExpect(jsonPath("$.totals[5]").value(10.0));
        report("PACKAGES", "")
                .andExpect(jsonPath("$.rows[0][7]").value(1))
                .andExpect(jsonPath("$.rows[0][8]").value(3));
        report("PROFESSIONALS", "")
                .andExpect(jsonPath("$.rows[0][2]").value(1))
                .andExpect(jsonPath("$.rows[0][3]").value(1))
                .andExpect(jsonPath("$.rows[0][5]").value(105.5))
                .andExpect(jsonPath("$.rows[0][7]").value(10.0));
        report("CLIENTS", "")
                .andExpect(jsonPath("$.rows[0][5]").value(105.5))
                .andExpect(jsonPath("$.rows[0][7]").value(170.5));
        send(get(REPORTS + "/RECEIVABLES").param("unitId", unit), ADMIN)
                .andExpect(jsonPath("$.totals[7]").value(170.5));
        report("COMMISSIONS", "").andExpect(jsonPath("$.totals[6]").value(10.0));
    }

    @Test
    void theSpreadsheetKeepsNumbersAsNumbersAndTextAsText() throws Exception {
        byte[] file = export("CLIENTS", "XLSX")
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        StringBuilder xml = new StringBuilder();
        // Ler em sequência falha se o zip fugir do padrão, como no arquivo que a biblioteca gera sozinha.
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                xml.append(new String(zip.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        // Um nome que começa com igual continua sendo texto, e não uma fórmula.
        assertThat(xml).contains("=Clara").contains("<v>105.50</v>").doesNotContain("<f>");
    }

    @Test
    void exportingIsAudited() throws Exception {
        String query = "?unitId=%s&from=%s&to=%s&clientId=%s&format=PDF".formatted(unit, TODAY, TODAY, client);
        send(get(REPORTS + "/CLIENTS/file" + query), ADMIN).andExpect(status().isOk());
        assertThat(jdbc.queryForObject(
                        "SELECT changes::text FROM audit_log WHERE action = 'report.exported' AND unit_id = ?::uuid",
                        String.class,
                        unit))
                .contains("Um cliente só")
                .doesNotContain("Clara");
    }

    @Test
    void thePeriodAndTheFiltersAreChecked() throws Exception {
        send(get(REPORTS + "/REVENUE"), ADMIN).andExpect(status().is4xxClientError());
        send(
                        get(REPORTS + "/REVENUE")
                                .param("from", TODAY.minusDays(400).toString())
                                .param("to", TODAY.toString()),
                        ADMIN)
                .andExpect(status().is4xxClientError());
        send(
                        get(REPORTS + "/PAYABLES")
                                .param("from", TODAY.toString())
                                .param("to", TODAY.toString())
                                .param("clientId", client),
                        ADMIN)
                .andExpect(status().is4xxClientError());
    }

    @Test
    void eachReportFollowsThePermissionOfItsData() throws Exception {
        String[] receptionist = {"appointment:read@" + unit, "client:read@" + unit, "sale:read@" + unit};
        send(get(REPORTS), receptionist).andExpect(jsonPath("$.length()").value(0));
        send(open("APPOINTMENTS"), receptionist).andExpect(status().isForbidden());

        String[] reader = {"report:read@" + unit, "appointment:read@" + unit, "sale:read"};
        List<String> types = JsonPath.read(body(send(get(REPORTS), reader)), "$[*].type");
        assertThat(types).containsExactly("SERVICES_PERFORMED", "APPOINTMENTS", "CANCELLATIONS", "NO_SHOWS");
        send(open("REVENUE"), reader).andExpect(status().isForbidden());
        send(open("APPOINTMENTS"), reader)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2));
        String other = createUnit();
        send(open("APPOINTMENTS"), "report:read", "appointment:read@" + other)
                .andExpect(jsonPath("$.totalItems").value(0));
        send(open("APPOINTMENTS").param("unitId", unit), "report:read", "appointment:read@" + other)
                .andExpect(status().isNotFound());
    }

    private static MockHttpServletRequestBuilder open(String type) {
        return get(REPORTS + "/" + type).param("from", TODAY.toString()).param("to", TODAY.toString());
    }

    private ResultActions report(String type, String filters) throws Exception {
        String query = "?unitId=%s&from=%s&to=%s&%s".formatted(unit, TODAY, TODAY, filters);
        return send(get(REPORTS + "/" + type + query), ADMIN).andExpect(status().isOk());
    }

    private ResultActions export(String type, String format) throws Exception {
        String query = "?unitId=%s&from=%s&to=%s&format=%s".formatted(unit, TODAY, TODAY, format);
        return send(get(REPORTS + "/" + type + "/file" + query), ADMIN);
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

    private ResultActions indicators() throws Exception {
        return send(
                        get("/api/v1/indicators")
                                .param("unitId", unit)
                                .param("month", YearMonth.from(TODAY).toString()),
                        ADMIN)
                .andExpect(status().isOk());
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
