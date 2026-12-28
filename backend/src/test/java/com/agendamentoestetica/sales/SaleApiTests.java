package com.agendamentoestetica.sales;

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
class SaleApiTests {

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
        "cash:operate"
    };
    private static final String SALES = "/api/v1/sales";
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

    /** Conta de R$ 230,50: um facial de 150 e uma massagem de 80,50. */
    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unit = createUnit();
        send(post("/api/v1/cash-sessions"), "{'unitId': '%s', 'openingAmount': 100}".formatted(unit), ADMIN)
                .andExpect(status().isCreated());
        String category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        String facial = createService("Facial", category, "150");
        String massage = createService("Massagem", category, "80.50");
        String ana = create(
                "/api/v1/professionals",
                "{'name': 'Ana', 'bond': 'EMPLOYEE', 'unitIds': ['%s'], 'serviceIds': ['%s', '%s']}"
                        .formatted(unit, facial, massage));
        send(put("/api/v1/professionals/" + ana + "/schedule"), """
                {'version': 0, 'unitId': '%s', 'periods': [
                    {'day': '%s', 'startsAt': '00:00', 'endsAt': '23:59'}]}""".formatted(unit, TODAY.getDayOfWeek()), ADMIN)
                .andExpect(status().isOk());
        String phone = "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
        client = create("/api/v1/clients", "{'name': 'Clara', 'phone': '%s'}".formatted(phone));
        String item = "{'serviceId': '%s', 'professionalId': '" + ana + "'}";
        appointment = create(
                "/api/v1/appointments",
                "{'unitId': '%s', 'clientId': '%s', 'startsAt': '%sT00:00', 'items': [%s, %s]}"
                        .formatted(unit, client, TODAY, item.formatted(facial), item.formatted(massage)));
        send(get(SALES).param("appointmentId", appointment), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(0));
        send(
                        put("/api/v1/appointments/" + appointment + "/status"),
                        "{'version': 0, 'status': 'IN_PROGRESS'}",
                        ADMIN)
                .andExpect(status().isOk());
        sale = JsonPath.read(
                send(get(SALES).param("appointmentId", appointment), ADMIN)
                        .andExpect(jsonPath("$.totalItems").value(1))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.items[0].id");
    }

    @Test
    void opensOnArrivalWithTheBookedPrices() throws Exception {
        send(get(SALES + "/" + sale), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sale.status").value("DUE"))
                .andExpect(jsonPath("$.sale.client.name").value("Clara"))
                .andExpect(jsonPath("$.sale.total").value(230.5))
                .andExpect(jsonPath("$.sale.balance").value(230.5))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].professionalName").value("Ana"))
                .andExpect(jsonPath("$.items[1].price").value(80.5))
                .andExpect(jsonPath("$.payments", hasSize(0)));
    }

    @Test
    void combinesPaymentsUntilTheTotal() throws Exception {
        pay("CASH", "100", ADMIN)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sale.status").value("PARTIAL"))
                .andExpect(jsonPath("$.sale.balance").value(130.5));
        pay("PIX", "130.51", ADMIN).andExpect(status().isConflict());
        send(get(SALES).param("unitId", unit).param("settled", "false"), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1));
        send(payments(), "{'requestId': '%s', 'method': 'CREDIT_CARD', 'amount': 130.5, 'installments': 3}"
                        .formatted(UUID.randomUUID()), ADMIN)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sale.status").value("PAID"))
                .andExpect(jsonPath("$.payments", hasSize(2)))
                .andExpect(jsonPath("$.payments[1].installments").value(3));
        pay("CASH", "0.01", ADMIN).andExpect(status().isConflict());
        send(get(SALES).param("unitId", unit).param("settled", "false"), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(0));
        send(get(SALES).param("unitId", unit).param("settled", "true").param("from", TODAY.toString()), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1));
        send(get("/api/v1/audit-logs").param("entityId", sale), ADMIN)
                .andExpect(jsonPath("$.items[0].action").value("sale.payment_registered"))
                .andExpect(jsonPath("$.items[0].entityName").value("Clara"));
    }

    @Test
    void refusesInvalidPayments() throws Exception {
        String request = "{'requestId': '%s', 'method': '%s', 'amount': %s, 'installments': %d}";
        for (String json : List.of(
                request.formatted(UUID.randomUUID(), "PIX", "10", 2),
                request.formatted(UUID.randomUUID(), "CREDIT_CARD", "10", 13),
                request.formatted(UUID.randomUUID(), "PIX", "0", 1),
                request.formatted(UUID.randomUUID(), "PIX", "-5", 1),
                request.formatted(UUID.randomUUID(), "PIX", "1.005", 1),
                request.formatted(UUID.randomUUID(), "CREDIT_CARD", "10", 1)
                        .replace("{", "{'authorizationCode': '4111 1111 1111 1111', "),
                "{'method': 'PIX', 'amount': 10}")) {
            send(payments(), json, ADMIN).andExpect(status().isBadRequest());
        }
    }

    @Test
    void theSameRequestIsRegisteredOnce() throws Exception {
        String json = "{'requestId': '%s', 'method': 'PIX', 'amount': 50}".formatted(UUID.randomUUID());
        List<Integer> statuses = inParallel(6, () -> statusOf(json));
        assertThat(statuses).containsOnly(201);
        send(get(SALES + "/" + sale), ADMIN)
                .andExpect(jsonPath("$.payments", hasSize(1)))
                .andExpect(jsonPath("$.sale.paid").value(50.0));
        send(payments(), json.replace("'amount': 50", "'amount': 60"), ADMIN).andExpect(status().isConflict());
    }

    @Test
    void simultaneousPaymentsNeverPassTheTotal() throws Exception {
        List<Integer> statuses = inParallel(
                8,
                () -> statusOf("{'requestId': '%s', 'method': 'CASH', 'amount': 100}".formatted(UUID.randomUUID())));
        assertThat(statuses).filteredOn(code -> code == 201).hasSize(2);
        assertThat(statuses).filteredOn(code -> code != 201).hasSize(6).containsOnly(409);
        send(get(SALES + "/" + sale), ADMIN).andExpect(jsonPath("$.sale.balance").value(30.5));
    }

    @Test
    void refundsUpToWhatWasPaid() throws Exception {
        String payment = JsonPath.read(
                pay("PIX", "230.50", ADMIN).andReturn().getResponse().getContentAsString(), "$.payments[0].id");
        String path = SALES + "/" + sale + "/payments/" + payment + "/refunds";
        String json = "{'requestId': '%s', 'amount': 200, 'reason': 'Valor errado'}".formatted(UUID.randomUUID());
        for (int i = 0; i < 2; i++) {
            send(post(path), json, ADMIN)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.sale.status").value("PARTIAL"))
                    .andExpect(jsonPath("$.sale.balance").value(200.0))
                    .andExpect(jsonPath("$.payments[0].refundable").value(30.5))
                    .andExpect(jsonPath("$.payments[0].refunds", hasSize(1)));
        }
        String another = "{'requestId': '%s', 'amount': 31, 'reason': 'x'}".formatted(UUID.randomUUID());
        send(post(path), another, ADMIN).andExpect(status().isConflict());
        send(post(path), another.replace("'x'", "' '"), ADMIN).andExpect(status().isBadRequest());
        send(post(path.replace(payment, UUID.randomUUID().toString())), another, ADMIN)
                .andExpect(status().isNotFound());
    }

    @Test
    void discountsChangeTheTotalButNotWhatWasPaid() throws Exception {
        String details = send(get(SALES + "/" + sale), ADMIN).andReturn().getResponse().getContentAsString();
        String facial = JsonPath.read(details, "$.items[0].id");
        String json = "{'version': %d, 'discounts': [{'itemId': '%s', 'amount': %s}], 'reason': '%s'}";
        MockHttpServletRequestBuilder path = put(SALES + "/" + sale + "/discounts");

        send(path, json.formatted(0, facial, "150.01", "Cortesia"), ADMIN).andExpect(status().isBadRequest());
        send(path, json.formatted(0, facial, "10", ""), ADMIN).andExpect(status().isBadRequest());
        send(path, json.formatted(0, UUID.randomUUID(), "10", "x"), ADMIN).andExpect(status().isBadRequest());
        send(path, json.formatted(0, facial, "50", "Aniversário"), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sale.subtotal").value(230.5))
                .andExpect(jsonPath("$.sale.total").value(180.5))
                .andExpect(jsonPath("$.items[0].total").value(100.0))
                .andExpect(jsonPath("$.discountReason").value("Aniversário"));
        send(path, json.formatted(0, facial, "60", "x"), ADMIN).andExpect(status().isConflict());

        pay("CASH", "180.50", ADMIN).andExpect(jsonPath("$.sale.status").value("PAID"));
        send(path, json.formatted(version(), facial, "60", "x"), ADMIN).andExpect(status().isConflict());
        send(path, "{'version': %d, 'discounts': []}".formatted(version()), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sale.balance").value(50.0))
                .andExpect(jsonPath("$.discountReason").doesNotHaveJsonPath());
    }

    @Test
    void eachPermissionReachesOnlyItsUnit() throws Exception {
        String[] reception = {"sale:read@" + unit, "payment:register@" + unit};
        send(get(SALES + "/" + sale), reception).andExpect(status().isOk());
        String payment = JsonPath.read(
                pay("CASH", "10", reception)
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.payments[0].id");
        send(
                        post(SALES + "/" + sale + "/payments/" + payment + "/refunds"),
                        "{'requestId': '%s', 'amount': 10, 'reason': 'x'}".formatted(UUID.randomUUID()),
                        reception)
                .andExpect(status().isForbidden());
        send(put(SALES + "/" + sale + "/discounts"), "{'version': 1, 'discounts': []}", reception)
                .andExpect(status().isForbidden());

        String other = createUnit();
        String[] stranger = {"sale:read@" + other, "payment:register@" + other};
        send(get(SALES + "/" + sale), stranger).andExpect(status().isNotFound());
        send(get(SALES), stranger).andExpect(jsonPath("$.totalItems").value(0));
        pay("CASH", "10", stranger).andExpect(status().isNotFound());
        send(get(SALES), "appointment:own").andExpect(status().isForbidden());
    }

    @Test
    void theDatabaseKeepsTheFinancialHistory() throws Exception {
        pay("CASH", "10", ADMIN).andExpect(status().isCreated());
        for (String sql : List.of(
                "UPDATE payment SET amount = 1 WHERE sale_id = ?::uuid",
                "DELETE FROM payment WHERE sale_id = ?::uuid",
                "DELETE FROM sale WHERE id = ?::uuid",
                "UPDATE sale SET paid = total + 1 WHERE id = ?::uuid")) {
            assertThatThrownBy(() -> jdbc.update(sql, sale)).isInstanceOf(DataAccessException.class);
        }
    }

    private MockHttpServletRequestBuilder payments() {
        return post(SALES + "/" + sale + "/payments");
    }

    private ResultActions pay(String method, String amount, String... authorities) throws Exception {
        return send(
                payments(),
                "{'requestId': '%s', 'method': '%s', 'amount': %s}".formatted(UUID.randomUUID(), method, amount),
                authorities);
    }

    private int statusOf(String json) throws Exception {
        return send(payments(), json, ADMIN).andReturn().getResponse().getStatus();
    }

    private static <T> List<T> inParallel(int times, Callable<T> task) throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(times)) {
            List<T> results = new ArrayList<>();
            for (Future<T> future : executor.invokeAll(Collections.nCopies(times, task))) {
                results.add(future.get());
            }
            return results;
        }
    }

    private long version() {
        return jdbc.queryForObject("SELECT version FROM sale WHERE id = ?::uuid", Long.class, sale);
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
