package com.agendamentoestetica.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
class CashApiTests {

    private static final String[] ADMIN = {
        "ROLE_ADMIN",
        "appointment:read",
        "appointment:manage",
        "client:manage",
        "professional:manage",
        "catalog:manage",
        "unit:manage",
        "audit:read",
        "sale:read",
        "sale:discount",
        "payment:register",
        "payment:refund",
        "deposit-policy:manage",
        "cash:operate"
    };
    private static final String SALES = "/api/v1/sales";
    private static final String CASH = "/api/v1/cash-sessions";
    private static final String APPOINTMENTS = "/api/v1/appointments";
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String actorId;
    private String unit;
    private String client;
    private String appointment;
    private String sale;
    private String facialItem;
    private String massageItem;

    /** Conta de R$ 230,50: um facial de 150 e uma massagem de 80,50. */
    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unit = createUnit();
        String category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        String facial = createService("Facial", category, "150");
        String massage = createService("Massagem", category, "80.50");
        String ana = create(
                "/api/v1/professionals",
                "{'name': 'Ana', 'bond': 'EMPLOYEE', 'unitIds': ['%s'], 'serviceIds': ['%s', '%s']}"
                        .formatted(unit, facial, massage));
        send(put("/api/v1/professionals/" + ana + "/schedule"), """
                {'version': 0, 'unitId': '%s', 'periods': [
                    {'day': '%s', 'startsAt': '00:00', 'endsAt': '23:59'}]}"""
                        .formatted(unit, TODAY.getDayOfWeek()), ADMIN)
                .andExpect(status().isOk());
        String phone = "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
        client = create("/api/v1/clients", "{'name': 'Clara', 'phone': '%s'}".formatted(phone));
        String item = "{'serviceId': '%s', 'professionalId': '" + ana + "'}";
        facialItem = item.formatted(facial);
        massageItem = item.formatted(massage);
        appointment = book(TODAY);
        send(
                        put(APPOINTMENTS + "/" + appointment + "/status"),
                        "{'version': 0, 'status': 'IN_PROGRESS'}",
                        ADMIN)
                .andExpect(status().isOk());
        sale = sale();
    }

    @Test
    void theCountComesBeforeTheExpectedAmount() throws Exception {
        pay(sale, "CASH", "10").andExpect(status().isConflict());
        pay(sale, "PIX", "30").andExpect(status().isCreated());
        String session = open("100");
        pay(sale, "CASH", "50.50").andExpect(status().isCreated());
        pay(sale, "PIX", "20").andExpect(status().isCreated());
        refund("CASH", "10").andExpect(status().isCreated());
        move(session, "SUPPLY", "5").andExpect(status().isCreated());
        move(session, "WITHDRAWAL", "40").andExpect(status().isCreated());

        send(get(CASH + "/" + session), ADMIN)
                .andExpect(jsonPath("$.session.open").value(true))
                .andExpect(jsonPath("$.session.expectedAmount").doesNotExist())
                .andExpect(jsonPath("$.summary").doesNotExist())
                .andExpect(jsonPath("$.movements", hasSize(2)));

        close(session, "100")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.expectedAmount").value(105.5))
                .andExpect(jsonPath("$.session.difference").value(-5.5))
                .andExpect(jsonPath("$.session.needsJustification").value(true))
                .andExpect(jsonPath("$.summary.methods", hasSize(2)))
                .andExpect(jsonPath("$.summary.methods[0].method").value("CASH"))
                .andExpect(jsonPath("$.summary.methods[0].received").value(50.5))
                .andExpect(jsonPath("$.summary.methods[0].returned").value(10.0))
                .andExpect(jsonPath("$.summary.methods[1].net").value(20.0))
                .andExpect(jsonPath("$.summary.supplied").value(5.0))
                .andExpect(jsonPath("$.summary.withdrawn").value(40.0))
                .andExpect(jsonPath("$.movements", hasSize(5)));
        close(session, "105.50").andExpect(status().isConflict());
        move(session, "SUPPLY", "5").andExpect(status().isConflict());
        pay(sale, "CASH", "1").andExpect(status().isConflict());
    }

    @Test
    void theDifferenceIsJustifiedOnceBeforeTheNextOpening() throws Exception {
        String session = open("100");
        close(session, "101").andExpect(jsonPath("$.session.difference").value(1.0));
        tryToOpen(unit, "101").andExpect(status().isConflict());
        justify(session)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.needsJustification").value(false))
                .andExpect(jsonPath("$.session.differenceReason").value("Troco errado"));
        justify(session).andExpect(status().isConflict());

        String next = open("101");
        justify(next).andExpect(status().isConflict());
        close(next, "101").andExpect(jsonPath("$.session.needsJustification").value(false));
        justify(next).andExpect(status().isConflict());
        send(get(CASH).param("unitId", unit).param("open", "false"), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].id").value(next));
    }

    @Test
    void nothingLeavesTheDrawerBeyondWhatItHas() throws Exception {
        String session = open("0");
        pay(sale, "CASH", "50").andExpect(status().isCreated());
        move(session, "WITHDRAWAL", "50.01").andExpect(status().isConflict());
        move(session, "WITHDRAWAL", "30").andExpect(status().isCreated());
        refund("CASH", "20.01").andExpect(status().isConflict());
        // A recusa desfaz o estorno inteiro.
        send(get(SALES + "/" + sale), ADMIN).andExpect(jsonPath("$.sale.paid").value(50.0));
        refund("CASH", "20").andExpect(status().isCreated());
        close(session, "0").andExpect(jsonPath("$.session.difference").value(0));
    }

    @Test
    void theSameMovementIsRegisteredOnce() throws Exception {
        String session = open("100");
        String json = "{'requestId': '%s', 'type': 'WITHDRAWAL', 'amount': %s, 'reason': 'Banco'}";
        UUID request = UUID.randomUUID();
        List<Integer> statuses = inParallel(Collections.nCopies(4, () -> send(
                        post(CASH + "/" + session + "/movements"), json.formatted(request, "10"), ADMIN)
                .andReturn()
                .getResponse()
                .getStatus()));
        assertThat(statuses).containsOnly(201);
        send(post(CASH + "/" + session + "/movements"), json.formatted(request, "11"), ADMIN)
                .andExpect(status().isConflict());
        close(session, "90").andExpect(jsonPath("$.session.difference").value(0));
    }

    @Test
    void aUnitHasOneOpenDrawer() throws Exception {
        List<Integer> statuses = inParallel(Collections.nCopies(
                6, () -> tryToOpen(unit, "10").andReturn().getResponse().getStatus()));
        assertThat(statuses).filteredOn(code -> code == 201).hasSize(1);
        assertThat(statuses).filteredOn(code -> code == 409).hasSize(5);
    }

    @Test
    void whatArrivesDuringTheClosingIsCountedOrRefused() throws Exception {
        String session = open("0");
        List<Callable<Integer>> tasks = new ArrayList<>(Collections.nCopies(
                5, () -> pay(sale, "CASH", "10").andReturn().getResponse().getStatus()));
        tasks.add(2, () -> close(session, "0").andReturn().getResponse().getStatus());
        long paid = inParallel(tasks).stream().filter(code -> code == 201).count();
        send(get(CASH + "/" + session), ADMIN)
                .andExpect(jsonPath("$.session.expectedAmount").value(paid * 10.0));
        send(get(SALES + "/" + sale), ADMIN).andExpect(jsonPath("$.sale.paid").value(paid * 10.0));
    }

    @Test
    void accessDependsOnTheUnit() throws Exception {
        String session = open("100");
        String[] stranger = {"cash:operate@" + createUnit()};
        send(get(CASH + "/" + session), stranger).andExpect(status().isNotFound());
        send(get(CASH), stranger).andExpect(jsonPath("$.totalItems").value(0));
        send(post(CASH + "/" + session + "/close"), "{'countedAmount': 100}", stranger)
                .andExpect(status().isNotFound());
        send(post(CASH), "{'unitId': '%s', 'openingAmount': 1}".formatted(unit), stranger)
                .andExpect(status().isNotFound());
        send(get(CASH), "sale:read").andExpect(status().isForbidden());
        // Quem recebe não precisa operar o caixa.
        send(
                        post(SALES + "/" + sale + "/payments"),
                        "{'requestId': '%s', 'method': 'CASH', 'amount': 10}".formatted(UUID.randomUUID()),
                        new String[] {"payment:register@" + unit})
                .andExpect(status().isCreated());
    }

    @Test
    void theDatabaseKeepsWhatWasRecorded() throws Exception {
        String session = open("100");
        move(session, "SUPPLY", "5").andExpect(status().isCreated());
        close(session, "1").andExpect(status().isOk());
        justify(session).andExpect(status().isOk());
        for (String sql : List.of(
                "UPDATE cash_session SET counted_amount = 105 WHERE id = ?::uuid",
                "UPDATE cash_session SET opening_amount = 1 WHERE id = ?::uuid",
                "UPDATE cash_session SET difference_reason = 'x' WHERE id = ?::uuid",
                "DELETE FROM cash_session WHERE id = ?::uuid",
                "UPDATE money_movement SET amount = 1 WHERE session_id = ?::uuid",
                "DELETE FROM money_movement WHERE session_id = ?::uuid")) {
            assertThatThrownBy(() -> jdbc.update(sql, session)).isInstanceOf(DataAccessException.class);
        }
    }

    private String open(String amount) throws Exception {
        return JsonPath.read(
                tryToOpen(unit, amount)
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.session.id");
    }

    private ResultActions tryToOpen(String unitId, String amount) throws Exception {
        return send(post(CASH), "{'unitId': '%s', 'openingAmount': %s}".formatted(unitId, amount), ADMIN);
    }

    private ResultActions move(String session, String type, String amount) throws Exception {
        return send(
                post(CASH + "/" + session + "/movements"),
                "{'requestId': '%s', 'type': '%s', 'amount': %s, 'reason': 'Troco'}"
                        .formatted(UUID.randomUUID(), type, amount),
                ADMIN);
    }

    private ResultActions close(String session, String counted) throws Exception {
        return send(post(CASH + "/" + session + "/close"), "{'countedAmount': %s}".formatted(counted), ADMIN);
    }

    private ResultActions justify(String session) throws Exception {
        return send(post(CASH + "/" + session + "/justification"), "{'reason': 'Troco errado'}", ADMIN);
    }

    /** Estorna do primeiro pagamento feito nessa forma. */
    private ResultActions refund(String method, String amount) throws Exception {
        List<String> payments = JsonPath.read(
                send(get(SALES + "/" + sale), ADMIN).andReturn().getResponse().getContentAsString(),
                "$.payments[?(@.method == '%s')].id".formatted(method));
        return send(
                post(SALES + "/" + sale + "/payments/" + payments.getFirst() + "/refunds"),
                "{'requestId': '%s', 'amount': %s, 'reason': 'Engano'}".formatted(UUID.randomUUID(), amount),
                ADMIN);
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

    private ResultActions pay(String sale, String method, String amount) throws Exception {
        return send(
                post(SALES + "/" + sale + "/payments"),
                "{'requestId': '%s', 'method': '%s', 'amount': %s}".formatted(UUID.randomUUID(), method, amount),
                ADMIN);
    }

    private String sale() throws Exception {
        return JsonPath.read(
                send(get(SALES).param("appointmentId", appointment), ADMIN)
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.items[0].id");
    }

    private String book(LocalDate day) throws Exception {
        return create(
                APPOINTMENTS,
                "{'unitId': '%s', 'clientId': '%s', 'startsAt': '%sT00:00', 'items': [%s, %s]}"
                        .formatted(unit, client, day, facialItem, massageItem));
    }

    private String createUnit() throws Exception {
        return create(
                "/api/v1/units", "{'name': '%s', 'timeZone': 'America/Sao_Paulo'}".formatted(unique("Unidade")));
    }

    private String createService(String name, String category, String price) throws Exception {
        return create(
                "/api/v1/services",
                "{'name': '%s', 'categoryId': '%s', 'durationMinutes': 30, 'price': %s}"
                        .formatted(unique(name), category, price));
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
