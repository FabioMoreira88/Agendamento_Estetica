package com.agendamentoestetica.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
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
class CardApiTests {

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
        "cash:operate",
        "card:manage"
    };
    private static final String RECEIVABLES = "/api/v1/card-receivables";
    private static final String SETTLEMENTS = "/api/v1/card-settlements";
    private static final String SALES = "/api/v1/sales";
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
    void aSaleBecomesInstallmentsWithTheRateOfTheDay() throws Exception {
        terms(false, "{'method': 'CREDIT_CARD', 'installments': 3, 'percent': 4.99, 'days': 30}")
                .andExpect(status().isOk());
        pay("CREDIT_CARD", "100", 3);
        terms(false, "{'method': 'CREDIT_CARD', 'installments': 3, 'percent': 9.99, 'days': 2}");
        pending()
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.items[0].amount").value(33.34))
                .andExpect(jsonPath("$.items[0].feePercent").value(4.99))
                .andExpect(jsonPath("$.items[0].fee").value(1.66))
                .andExpect(jsonPath("$.items[0].net").value(31.68))
                .andExpect(jsonPath("$.items[0].dueOn").value(weekday(30)))
                .andExpect(jsonPath("$.items[0].overdue").value(false))
                .andExpect(jsonPath("$.items[1].amount").value(33.33))
                .andExpect(jsonPath("$.items[1].dueOn").value(weekday(60)))
                .andExpect(jsonPath("$.items[2].dueOn").value(weekday(90)));
        send(get("/api/v1/card-receivables/summary").param("unitId", unit), ADMIN)
                .andExpect(jsonPath("$.overdue").value(0))
                .andExpect(jsonPath("$.total").value(95.02));
    }

    @Test
    void anticipatedInstallmentsArriveTogether() throws Exception {
        terms(true, "{'method': 'CREDIT_CARD', 'installments': 2, 'percent': 10, 'days': 1}");
        pay("CREDIT_CARD", "50", 2);
        pending().andExpect(jsonPath("$.items[*].dueOn", contains(weekday(1), weekday(1))));
    }

    @Test
    void aMissingRateDoesNotBlockThePayment() throws Exception {
        pay("DEBIT_CARD", "50", 1);
        pay("PIX", "50", 1);
        pending()
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].feePercent").doesNotExist())
                .andExpect(jsonPath("$.items[0].net").value(50.0))
                .andExpect(jsonPath("$.items[0].dueOn").value(weekday(1)));
    }

    @Test
    void aRefundReducesWhatHasNotArrived() throws Exception {
        terms(false, "{'method': 'CREDIT_CARD', 'installments': 3, 'percent': 10, 'days': 30}");
        String payment = pay("CREDIT_CARD", "100", 3);
        refund(payment, "99.99");
        // O centavo que sobra fica em uma parcela só, e nenhuma passa do próprio valor.
        List<Double> amounts = JsonPath.read(
                pending().andReturn().getResponse().getContentAsString(), "$.items[*].amount");
        assertThat(amounts).containsExactly(0.01);
        refund(payment, "0.01");
        pending().andExpect(jsonPath("$.totalItems").value(0));
        list("CANCELLED").andExpect(jsonPath("$.totalItems").value(3));
    }

    @Test
    void aRefundOfWhatArrivedIsDeductedFromAnotherDeposit() throws Exception {
        terms(false, "{'method': 'CREDIT_CARD', 'installments': 2, 'percent': 10, 'days': 30}");
        String payment = pay("CREDIT_CARD", "100", 2);
        settle("45", null, pendingIds().getFirst()).andExpect(status().isCreated());
        refund(payment, "80");
        pending()
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].type").value("SALE_REFUND"))
                .andExpect(jsonPath("$.items[0].amount").value(-30.0))
                .andExpect(jsonPath("$.items[0].net").value(-27.0));
        settle("0", "x", pendingIds().getFirst()).andExpect(status().isConflict());
        pay("DEBIT_CARD", "60", 1);
        settle("33", null, pendingIds().toArray(String[]::new)).andExpect(status().isCreated());
        pending().andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void theStatementMayDifferWithAReasonAndTheCheckMayBeUndone() throws Exception {
        pay("DEBIT_CARD", "50", 1);
        String id = pendingIds().getFirst();
        settle("49", null, id).andExpect(status().isBadRequest());
        send(post(SETTLEMENTS), settlement(TODAY.plusDays(1), "50", null, id), ADMIN)
                .andExpect(status().isBadRequest());
        String settlement = JsonPath.read(
                settle("49", "Taxa não cadastrada", id)
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.expectedAmount").value(50.0))
                        .andExpect(jsonPath("$.difference").value(-1.0))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.id");
        settle("50", null, id).andExpect(status().isConflict());
        list("SETTLED").andExpect(jsonPath("$.totalItems").value(1));

        String undo = SETTLEMENTS + "/" + settlement + "/reversal";
        send(post(undo), "{'reason': 'Dia errado'}", ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reversalReason").value("Dia errado"));
        send(post(undo), "{'reason': 'Dia errado'}", ADMIN).andExpect(status().isConflict());
        settle("50", null, id).andExpect(status().isCreated());
        send(get(SETTLEMENTS).param("unitId", unit), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(2));
    }

    @Test
    void aReceivableIsCheckedOnce() throws Exception {
        pay("DEBIT_CARD", "50", 1);
        String id = pendingIds().getFirst();
        List<Integer> statuses = inParallel(Collections.nCopies(
                5, () -> settle("50", null, id).andReturn().getResponse().getStatus()));
        assertThat(statuses).filteredOn(code -> code == 201).hasSize(1);
        assertThat(statuses).filteredOn(code -> code == 409).hasSize(4);
    }

    @Test
    void termsAreValidatedAndAudited() throws Exception {
        terms(false, "{'method': 'PIX', 'installments': 1, 'percent': 1, 'days': 0}")
                .andExpect(status().isBadRequest());
        terms(false, "{'method': 'DEBIT_CARD', 'installments': 2, 'percent': 1, 'days': 1}")
                .andExpect(status().isBadRequest());
        String debit = "{'method': 'DEBIT_CARD', 'installments': 1, 'percent': 1.5, 'days': 1}";
        terms(false, debit + "," + debit).andExpect(status().isBadRequest());
        terms(false, debit).andExpect(status().isOk());
        terms(true, debit).andExpect(status().isOk());
        terms(false, "").andExpect(jsonPath("$.rates", hasSize(0)));
        send(get("/api/v1/card-terms/" + unit), ADMIN).andExpect(jsonPath("$.anticipated").value(false));
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM audit_log WHERE action = 'unit.card_terms_changed' AND unit_id = ?::uuid",
                        Integer.class,
                        unit))
                .isEqualTo(3);
    }

    @Test
    void accessDependsOnTheUnit() throws Exception {
        pay("DEBIT_CARD", "50", 1);
        String id = pendingIds().getFirst();
        String[] stranger = {"card:manage@" + createUnit()};
        send(get(RECEIVABLES), stranger).andExpect(jsonPath("$.totalItems").value(0));
        send(get("/api/v1/card-receivables/summary"), stranger)
                .andExpect(jsonPath("$.total").value(0));
        send(get("/api/v1/card-terms/" + unit), stranger).andExpect(status().isNotFound());
        send(post(SETTLEMENTS), settlement(TODAY, "50", null, id), stranger)
                .andExpect(status().isNotFound());
        send(get(RECEIVABLES), "cash:operate").andExpect(status().isForbidden());
    }

    @Test
    void theDatabaseKeepsWhatWasRecorded() throws Exception {
        pay("DEBIT_CARD", "50", 1);
        settle("50", null, pendingIds().getFirst()).andExpect(status().isCreated());
        for (String sql : List.of(
                "UPDATE card_receivable SET gross = 1 WHERE unit_id = ?::uuid",
                "UPDATE card_receivable SET refunded = 1 WHERE unit_id = ?::uuid",
                "DELETE FROM card_receivable WHERE unit_id = ?::uuid",
                "UPDATE card_settlement SET received_amount = 1 WHERE unit_id = ?::uuid",
                "DELETE FROM card_settlement WHERE unit_id = ?::uuid")) {
            assertThatThrownBy(() -> jdbc.update(sql, unit)).isInstanceOf(DataAccessException.class);
        }
    }

    private ResultActions terms(boolean anticipated, String rates) throws Exception {
        return send(
                put("/api/v1/card-terms/" + unit),
                "{'anticipated': %b, 'rates': [%s]}".formatted(anticipated, rates),
                ADMIN);
    }

    private ResultActions list(String status) throws Exception {
        return send(get(RECEIVABLES).param("unitId", unit).param("status", status), ADMIN)
                .andExpect(status().isOk());
    }

    private ResultActions pending() throws Exception {
        return list("PENDING");
    }

    private List<String> pendingIds() throws Exception {
        return JsonPath.read(pending().andReturn().getResponse().getContentAsString(), "$.items[*].id");
    }

    private ResultActions settle(String amount, String reason, String... ids) throws Exception {
        return send(post(SETTLEMENTS), settlement(TODAY, amount, reason, ids), ADMIN);
    }

    private static String settlement(LocalDate day, String amount, String reason, String... ids) {
        return "{'receivableIds': ['%s'], 'receivedOn': '%s', 'receivedAmount': %s, 'differenceReason': %s}"
                .formatted(String.join("','", ids), day, amount, reason == null ? null : "'" + reason + "'");
    }

    private void refund(String payment, String amount) throws Exception {
        send(
                        post(SALES + "/" + sale + "/payments/" + payment + "/refunds"),
                        "{'requestId': '%s', 'amount': %s, 'reason': 'Engano'}".formatted(UUID.randomUUID(), amount),
                        ADMIN)
                .andExpect(status().isCreated());
    }

    /** Daqui a tantos dias, ou na segunda-feira seguinte quando cai no fim de semana. */
    private static String weekday(int days) {
        LocalDate date = TODAY.plusDays(days);
        while (date.getDayOfWeek().getValue() > 5) {
            date = date.plusDays(1);
        }
        return date.toString();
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

    /** Devolve o id do pagamento. */
    private String pay(String method, String amount, int installments) throws Exception {
        List<String> payments = JsonPath.read(
                send(
                                post(SALES + "/" + sale + "/payments"),
                                "{'requestId': '%s', 'method': '%s', 'amount': %s, 'installments': %d}"
                                        .formatted(UUID.randomUUID(), method, amount, installments),
                                ADMIN)
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.payments[*].id");
        return payments.getLast();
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
