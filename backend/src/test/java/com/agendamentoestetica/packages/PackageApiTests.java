package com.agendamentoestetica.packages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class PackageApiTests {

    private static final String[] ADMIN = {
        "ROLE_ADMIN",
        "appointment:read",
        "appointment:manage",
        "client:manage",
        "professional:manage",
        "catalog:manage",
        "unit:manage",
        "sale:read",
        "sale:discount",
        "payment:register",
        "payment:refund",
        "cash:operate",
        "commission:manage",
        "cash-flow:manage",
        "package:sell",
        "package:manage"
    };
    private static final String SALES = "/api/v1/sales";
    private static final String APPOINTMENTS = "/api/v1/appointments";
    private static final String COMMISSIONS = "/api/v1/commissions";
    private static final String TEMPLATES = "/api/v1/package-templates";
    private static final String PACKAGES = "/api/v1/client-packages";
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
    private String template;
    private int hour;

    /** Pacote de 3 faciais por R$ 100. O avulso custa 150 e tem comissão de 40%. A massagem custa 80,50. */
    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unit = createUnit();
        category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        facial = createService("Facial", "150", ", 'costs': {'commissionType': 'PERCENT', 'commissionValue': 40}");
        massage = createService("Massagem", "80.50", "");
        ana = createProfessional("EMPLOYEE");
        String phone = "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
        client = create("/api/v1/clients", "{'name': 'Clara', 'phone': '%s'}".formatted(phone));
        template = create(TEMPLATES, templateJson(unique("Pacote"), 90, item(facial, 3, "100")));
    }

    @Test
    void aSessionIsUsedOnArrivalAndIsNotCharged() throws Exception {
        String sold = sell();
        String visit = book(facial, massage);
        coverage(visit)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].number").value(1))
                .andExpect(jsonPath("$[0].used").value(false))
                .andExpect(jsonPath("$[0].packageBalance").value(100.0));
        arrive(visit);
        coverage(visit).andExpect(jsonPath("$[0].used").value(true));
        saleOf(visit).andExpect(jsonPath("$.items[0].total").value(80.5));
        details(sold)
                .andExpect(jsonPath("$.clientPackage.remaining").value(2))
                .andExpect(jsonPath("$.sessions[0].value").value(33.33))
                .andExpect(jsonPath("$.sessions[0].professionalName").value("Ana"));
    }

    @Test
    void aFullyCoveredVisitHasNoSaleAndTheDepositBecomesCredit() throws Exception {
        sell();
        String visit = book(facial);
        send(
                        post("/api/v1/deposits"),
                        "{'requestId': '%s', 'appointmentId': '%s', 'method': 'PIX', 'amount': 20}"
                                .formatted(UUID.randomUUID(), visit),
                        ADMIN)
                .andExpect(status().isCreated());
        arrive(visit);
        saleOf(visit).andExpect(jsonPath("$.totalItems").value(0));
        credit().andExpect(jsonPath("$.balance").value(20.0));
        complete(visit);
    }

    @Test
    void theSessionsAddUpToThePriceAndThenTheServiceIsCharged() throws Exception {
        String sold = sell();
        for (int visit = 0; visit < 3; visit++) {
            arrive(book(facial));
        }
        details(sold)
                .andExpect(jsonPath("$.clientPackage.status").value("FINISHED"))
                .andExpect(jsonPath("$.sessions[1].value").value(33.34))
                .andExpect(jsonPath("$.sessions[2].value").value(33.33));
        String fourth = book(facial);
        arrive(fourth);
        saleOf(fourth).andExpect(jsonPath("$.items[0].total").value(150.0));
        cancel(sold, "100").andExpect(status().isConflict());
    }

    @Test
    void theCommissionFollowsThePackageAndThePartnerWaitsForThePayment() throws Exception {
        ana = createProfessional("PARTNER");
        String sold = sell();
        pay(sold, "50");
        String visit = book(facial);
        arrive(visit);
        complete(visit);
        // 40% de 33,33, e metade do pacote está paga.
        commissions()
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].service", containsString("(sessão 1 de 3)")))
                .andExpect(jsonPath("$.items[0].base").value(33.33))
                .andExpect(jsonPath("$.items[0].amount").value(13.33))
                .andExpect(jsonPath("$.items[0].payable").value(6.67));
        discount(sold, "10");
        commissions()
                .andExpect(jsonPath("$.items[0].base").value(30.0))
                .andExpect(jsonPath("$.items[0].amount").value(12.0));
        pay(sold, "40");
        commissions().andExpect(jsonPath("$.items[0].payable").value(12.0));
    }

    @Test
    void cancellingReturnsWhatWasNotUsedAsCredit() throws Exception {
        String sold = sell();
        pay(sold, "60");
        pay(sold, "40");
        String visit = book(facial);
        arrive(visit);
        complete(visit);
        details(sold)
                .andExpect(jsonPath("$.cancellationPreview.used").value(33.33))
                .andExpect(jsonPath("$.cancellationPreview.credit").value(66.67));
        cancel(sold, "100").andExpect(status().isConflict());
        cancel(sold, "66.67")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientPackage.status").value("CANCELLED"))
                .andExpect(jsonPath("$.clientPackage.total").value(33.33))
                .andExpect(jsonPath("$.clientPackage.balance").value(0.0));
        credit().andExpect(jsonPath("$.balance").value(66.67));
        sale(sold)
                .andExpect(jsonPath("$.sale.cancelled").value(66.67))
                .andExpect(jsonPath("$.payments[0].refunds[0].credited").value(true));
        commissions().andExpect(jsonPath("$.items[0].payable").value(13.33));
        cancel(sold, "0").andExpect(status().isConflict());
        String next = book(facial);
        arrive(next);
        saleOf(next).andExpect(jsonPath("$.items[0].total").value(150.0));
    }

    @Test
    void cancellingAnUnpaidPackageLeavesOnlyTheUsedSessionsToPay() throws Exception {
        String sold = sell();
        arrive(book(facial));
        details(sold).andExpect(jsonPath("$.cancellationPreview.owed").value(33.33));
        cancel(sold, "0")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientPackage.balance").value(33.33));
        credit().andExpect(jsonPath("$.balance").value(0));
    }

    @Test
    void anExpiredPackageCoversAgainAfterAnExtension() throws Exception {
        String sold = sell();
        jdbc.update(
                "UPDATE client_package SET sold_on = ?, expires_on = ? WHERE id = ?::uuid",
                TODAY.minusDays(91),
                TODAY.minusDays(1),
                sold);
        String visit = book(facial);
        coverage(visit).andExpect(jsonPath("$.length()").value(0));
        list("EXPIRED").andExpect(jsonPath("$.totalItems").value(1));
        list("ACTIVE").andExpect(jsonPath("$.totalItems").value(0));
        extend(sold, TODAY.minusDays(1)).andExpect(status().isBadRequest());
        extend(sold, TODAY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.extensions[0].reason").value("Viagem"));
        list("ACTIVE").andExpect(jsonPath("$.totalItems").value(1));
        list("FINISHED").andExpect(jsonPath("$.totalItems").value(0));
        coverage(visit).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void theFirstToExpireIsUsedFirst() throws Exception {
        String later = sell();
        template = create(TEMPLATES, templateJson(unique("Curto"), 10, item(facial, 1, "50")));
        String sooner = sell();
        arrive(book(facial));
        arrive(book(facial));
        details(sooner).andExpect(jsonPath("$.clientPackage.remaining").value(0));
        details(later).andExpect(jsonPath("$.clientPackage.remaining").value(2));
    }

    /** Duas chegadas disputam a última sessão, e só uma delas pode usá-la. */
    @Test
    void theLastSessionIsUsedOnce() throws Exception {
        template = create(TEMPLATES, templateJson(unique("Único"), 10, item(facial, 1, "50")));
        String sold = sell();
        String first = book(facial);
        String second = book(facial);
        List<Integer> statuses = inParallel(List.<Callable<Integer>>of(
                () -> changeStatus(first, 0, "IN_PROGRESS").andReturn().getResponse().getStatus(),
                () -> changeStatus(second, 0, "IN_PROGRESS").andReturn().getResponse().getStatus()));
        assertThat(statuses).containsOnly(200);
        details(sold).andExpect(jsonPath("$.sessions.length()").value(1));
        send(get(SALES).param("clientId", client).param("unitId", unit), ADMIN)
                .andExpect(jsonPath("$.items[?(@.appointmentId)]", hasSize(1)));
    }

    @Test
    void theIndicatorsCountEachSessionAndNotTheSale() throws Exception {
        String sold = sell();
        pay(sold, "100");
        indicators().andExpect(jsonPath("$.grossRevenue").value(0));
        arrive(book(facial));
        indicators()
                .andExpect(jsonPath("$.grossRevenue").value(33.33))
                .andExpect(jsonPath("$.packageSessions").value(33.33));
    }

    @Test
    void changingATemplateKeepsWhatWasSold() throws Exception {
        String sold = sell();
        String name = unique("Outro");
        send(
                        put(TEMPLATES + "/" + template),
                        "{'version': 0, 'active': false, "
                                + templateJson(name, 30, item(massage, 5, "300")).substring(1),
                        ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regularPrice").value(402.5))
                .andExpect(jsonPath("$.sellable").value(false));
        details(sold).andExpect(jsonPath("$.clientPackage.items[0].sessions").value(3));
        send(post(PACKAGES), sellJson(UUID.randomUUID()), ADMIN).andExpect(status().isBadRequest());
        send(post(TEMPLATES), templateJson(name.toUpperCase(Locale.ROOT), 30, item(facial, 1, "1")), ADMIN)
                .andExpect(status().isConflict());
        send(post(TEMPLATES), templateJson(unique("X"), 30, item(facial, 1, "1") + ", " + item(facial, 2, "1")), ADMIN)
                .andExpect(status().isBadRequest());
    }

    @Test
    void theSameRequestSellsOnce() throws Exception {
        UUID request = UUID.randomUUID();
        for (int attempt = 0; attempt < 2; attempt++) {
            send(post(PACKAGES), sellJson(request), ADMIN).andExpect(status().isCreated());
        }
        list("ACTIVE").andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void accessDependsOnThePermissionAndTheUnit() throws Exception {
        String[] desk = {"package:sell@" + unit};
        String sold = JsonPath.read(
                body(send(post(PACKAGES), sellJson(UUID.randomUUID()), desk).andExpect(status().isCreated())),
                "$.clientPackage.id");
        String cancellation = "{'version': 0, 'expectedCredit': 0, 'reason': 'Desistiu'}";
        send(post(PACKAGES + "/" + sold + "/cancellation"), cancellation, desk).andExpect(status().isForbidden());
        send(post(TEMPLATES), templateJson(unique("X"), 30, item(facial, 1, "1")), desk)
                .andExpect(status().isForbidden());

        String other = createUnit();
        String[] stranger = {"package:sell@" + other, "package:manage@" + other};
        send(post(PACKAGES), sellJson(UUID.randomUUID()), stranger).andExpect(status().isNotFound());
        send(get(PACKAGES), stranger).andExpect(jsonPath("$.totalItems").value(0));
        send(get(PACKAGES).param("clientId", client), stranger).andExpect(jsonPath("$.totalItems").value(1));
        send(post(PACKAGES + "/" + sold + "/cancellation"), cancellation, stranger)
                .andExpect(status().isForbidden());
        send(get(PACKAGES), "sale:read").andExpect(status().isForbidden());
    }

    @Test
    void eachUnitHasItsOwnPackages() throws Exception {
        String sold = sell();
        String center = unit;
        String name = unique("Verão");
        create(TEMPLATES, templateJson(name, 30, item(facial, 2, "90")));
        String[] manager = {"package:sell@" + center, "package:manage@" + center};

        unit = createUnit();
        ana = createProfessional("EMPLOYEE");
        send(post(TEMPLATES), templateJson(name, 30, item(facial, 2, "70")), manager)
                .andExpect(status().isNotFound());
        // O mesmo nome vale em outra unidade, com outro preço.
        String other = create(TEMPLATES, templateJson(name, 30, item(facial, 2, "70")));
        send(get(TEMPLATES), manager)
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].unit.id", everyItem(is(center))));
        send(get(TEMPLATES).param("unitId", unit), manager)
                .andExpect(jsonPath("$.length()").value(0));
        send(get(TEMPLATES).param("unitId", unit), ADMIN)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(other));
        send(
                        put(TEMPLATES + "/" + other),
                        "{'version': 0, 'active': false, "
                                + templateJson(name, 30, item(facial, 2, "70")).substring(1),
                        manager)
                .andExpect(status().isNotFound());

        // A sessão comprada na primeira unidade não cobre um atendimento na segunda.
        String visit = book(facial);
        coverage(visit).andExpect(jsonPath("$.length()").value(0));
        arrive(visit);
        saleOf(visit).andExpect(jsonPath("$.items[0].total").value(150.0));
        details(sold).andExpect(jsonPath("$.clientPackage.remaining").value(3));
    }

    @Test
    void theDatabaseKeepsWhatWasRecorded() throws Exception {
        sell();
        arrive(book(facial));
        for (String sql : List.of(
                "UPDATE package_session SET number = 9 WHERE unit_id = ?::uuid",
                "DELETE FROM package_session WHERE unit_id = ?::uuid",
                "DELETE FROM client_package WHERE unit_id = ?::uuid")) {
            assertThatThrownBy(() -> jdbc.update(sql, unit)).isInstanceOf(DataAccessException.class);
        }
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

    private static String item(String service, int sessions, String price) {
        return "{'serviceId': '%s', 'sessions': %d, 'price': %s}".formatted(service, sessions, price);
    }

    private String templateJson(String name, int days, String items) {
        return "{'unitId': '%s', 'name': '%s', 'validityDays': %d, 'items': [%s]}"
                .formatted(unit, name, days, items);
    }

    private String sellJson(UUID request) {
        return "{'requestId': '%s', 'clientId': '%s', 'templateId': '%s'}"
                .formatted(request, client, template);
    }

    private String sell() throws Exception {
        return JsonPath.read(
                body(send(post(PACKAGES), sellJson(UUID.randomUUID()), ADMIN).andExpect(status().isCreated())),
                "$.clientPackage.id");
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

    private ResultActions coverage(String appointment) throws Exception {
        return send(get(PACKAGES + "/coverage").param("appointmentId", appointment), ADMIN)
                .andExpect(status().isOk());
    }

    private ResultActions saleOf(String appointment) throws Exception {
        return send(get(SALES).param("appointmentId", appointment), ADMIN).andExpect(status().isOk());
    }

    private ResultActions details(String sold) throws Exception {
        return send(get(PACKAGES + "/" + sold), ADMIN).andExpect(status().isOk());
    }

    private ResultActions sale(String sold) throws Exception {
        return send(get(SALES + "/" + saleId(sold)), ADMIN).andExpect(status().isOk());
    }

    private String saleId(String sold) throws Exception {
        return JsonPath.read(body(details(sold)), "$.clientPackage.saleId");
    }

    private ResultActions list(String status) throws Exception {
        return send(get(PACKAGES).param("unitId", unit).param("status", status), ADMIN)
                .andExpect(status().isOk());
    }

    private ResultActions credit() throws Exception {
        return send(get("/api/v1/clients/" + client + "/credit"), ADMIN).andExpect(status().isOk());
    }

    private ResultActions commissions() throws Exception {
        return send(get(COMMISSIONS).param("unitId", unit), ADMIN).andExpect(status().isOk());
    }

    private ResultActions indicators() throws Exception {
        return send(
                        get("/api/v1/indicators")
                                .param("unitId", unit)
                                .param("month", YearMonth.from(TODAY).toString()),
                        ADMIN)
                .andExpect(status().isOk());
    }

    private void pay(String sold, String amount) throws Exception {
        send(
                        post(SALES + "/" + saleId(sold) + "/payments"),
                        "{'requestId': '%s', 'method': 'PIX', 'amount': %s}".formatted(UUID.randomUUID(), amount),
                        ADMIN)
                .andExpect(status().isCreated());
    }

    private void discount(String sold, String amount) throws Exception {
        String details = body(sale(sold));
        send(
                        put(SALES + "/" + saleId(sold) + "/discounts"),
                        "{'version': %s, 'discounts': [{'itemId': '%s', 'amount': %s}], 'reason': 'Cortesia'}"
                                .formatted(
                                        JsonPath.read(details, "$.sale.version").toString(),
                                        JsonPath.read(details, "$.items[0].id"),
                                        amount),
                        ADMIN)
                .andExpect(status().isOk());
    }

    private ResultActions extend(String sold, LocalDate until) throws Exception {
        return send(
                post(PACKAGES + "/" + sold + "/extension"),
                "{'version': 0, 'expiresOn': '%s', 'reason': 'Viagem'}".formatted(until),
                ADMIN);
    }

    private ResultActions cancel(String sold, String credit) throws Exception {
        String version = JsonPath.read(body(details(sold)), "$.clientPackage.version").toString();
        return send(
                post(PACKAGES + "/" + sold + "/cancellation"),
                "{'version': %s, 'expectedCredit': %s, 'reason': 'Mudou de cidade'}".formatted(version, credit),
                ADMIN);
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private static <T> List<T> inParallel(List<Callable<T>> tasks) throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(tasks.size())) {
            List<T> results = new ArrayList<>();
            for (Future<T> future : executor.invokeAll(tasks)) {
                results.add(future.get());
            }
            return results;
        }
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
