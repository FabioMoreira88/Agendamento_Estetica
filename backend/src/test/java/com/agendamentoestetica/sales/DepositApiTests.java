package com.agendamentoestetica.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
class DepositApiTests {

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
    private static final String DEPOSITS = "/api/v1/deposits";
    private static final String APPOINTMENTS = "/api/v1/appointments";
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    /** Sempre em outro dia da semana, para não repetir o período de trabalho de hoje. */
    private static final LocalDate NEXT_WEEK = TODAY.plusDays(8);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String actorId;
    private String unit;
    private String client;
    private String appointment;
    private String facialItem;
    private String massageItem;

    /** Agendamento de hoje, de R$ 230,50: um facial de 150 e uma massagem de 80,50. */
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
                    {'day': '%s', 'startsAt': '00:00', 'endsAt': '23:59'},
                    {'day': '%s', 'startsAt': '00:00', 'endsAt': '23:59'}]}"""
                        .formatted(unit, TODAY.getDayOfWeek(), NEXT_WEEK.getDayOfWeek()), ADMIN)
                .andExpect(status().isOk());
        String phone = "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
        client = create("/api/v1/clients", "{'name': 'Clara', 'phone': '%s'}".formatted(phone));
        String item = "{'serviceId': '%s', 'professionalId': '" + ana + "'}";
        facialItem = item.formatted(facial);
        massageItem = item.formatted(massage);
        appointment = book(TODAY);
    }

    @Test
    void entersTheSaleOnArrival() throws Exception {
        deposit("PIX", "100")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].status").value("HELD"))
                .andExpect(jsonPath("$[0].cancellable").value(false));
        deposit("CASH", "130.51").andExpect(status().isConflict());
        changeStatus("IN_PROGRESS", null).andExpect(status().isOk());
        send(get(SALES + "/" + sale()), ADMIN)
                .andExpect(jsonPath("$.sale.paid").value(100.0))
                .andExpect(jsonPath("$.sale.balance").value(130.5))
                .andExpect(jsonPath("$.payments[0].method").value("DEPOSIT"));
        list().andExpect(jsonPath("$[0].status").value("APPLIED"));
        deposit("PIX", "10").andExpect(status().isConflict());
        credit().andExpect(jsonPath("$.balance").value(0));
    }

    @Test
    void whatExceedsTheNewTotalBecomesCredit() throws Exception {
        deposit("PIX", "200").andExpect(status().isCreated());
        // Só a massagem, de R$ 80,50.
        send(
                        patch(APPOINTMENTS + "/" + appointment),
                        "{'version': 0, 'items': [%s]}".formatted(massageItem),
                        ADMIN)
                .andExpect(status().isOk());
        changeStatus("IN_PROGRESS", null).andExpect(status().isOk());
        send(get(SALES + "/" + sale()), ADMIN).andExpect(jsonPath("$.sale.status").value("PAID"));
        credit().andExpect(jsonPath("$.balance").value(119.5));
    }

    @Test
    void cancellingInTimeBecomesCreditThatPaysOrIsPaidOut() throws Exception {
        String today = appointment;
        appointment = book(NEXT_WEEK);
        deposit("PIX", "100").andExpect(status().isCreated());
        changeStatus("CANCELLED", "CLIENT").andExpect(status().isOk());
        list().andExpect(jsonPath("$[0].status").value("CREDITED"));
        credit()
                .andExpect(jsonPath("$.balance").value(100.0))
                .andExpect(jsonPath("$.entries[0].type").value("DEPOSIT"));

        appointment = today;
        changeStatus("IN_PROGRESS", null).andExpect(status().isOk());
        String sale = sale();
        pay(sale, "CLIENT_CREDIT", "100.01").andExpect(status().isConflict());
        pay(sale, "DEPOSIT", "10").andExpect(status().isBadRequest());
        String payment = JsonPath.read(
                pay(sale, "CLIENT_CREDIT", "60")
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.sale.paid").value(60.0))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.payments[0].id");
        credit().andExpect(jsonPath("$.balance").value(40.0));
        send(
                        post(SALES + "/" + sale + "/payments/" + payment + "/refunds"),
                        "{'requestId': '%s', 'amount': 20, 'reason': 'Engano'}".formatted(UUID.randomUUID()),
                        ADMIN)
                .andExpect(status().isCreated());
        credit().andExpect(jsonPath("$.balance").value(60.0));

        String payout = "{'requestId': '%s', 'unitId': '%s', 'method': 'PIX', 'amount': %s, 'reason': 'Pediu de volta'}";
        String path = "/api/v1/clients/" + client + "/credit/payouts";
        send(post(path), payout.formatted(UUID.randomUUID(), unit, "60.01"), ADMIN)
                .andExpect(status().isConflict());
        String valid = payout.formatted(UUID.randomUUID(), unit, "50");
        send(post(path), valid, new String[] {"payment:refund@" + createUnit()}).andExpect(status().isForbidden());
        for (int i = 0; i < 2; i++) {
            send(post(path), valid, ADMIN)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.balance").value(10.0));
        }
        send(post(path), valid.replace("'amount': 50", "'amount': 5"), ADMIN).andExpect(status().isConflict());
    }

    @Test
    void theSameCreditIsNotSpentTwice() throws Exception {
        appointment = book(NEXT_WEEK);
        deposit("PIX", "100").andExpect(status().isCreated());
        changeStatus("CANCELLED", "ESTABLISHMENT").andExpect(status().isOk());
        List<Integer> statuses = inParallel(6, () -> send(
                        post("/api/v1/clients/" + client + "/credit/payouts"),
                        "{'requestId': '%s', 'unitId': '%s', 'method': 'CASH', 'amount': 40, 'reason': 'x'}"
                                .formatted(UUID.randomUUID(), unit),
                        ADMIN)
                .andReturn()
                .getResponse()
                .getStatus());
        assertThat(statuses).filteredOn(code -> code == 201).hasSize(2);
        credit().andExpect(jsonPath("$.balance").value(20.0));
    }

    @Test
    void lateCancellationKeepsTheDepositUnlessTheEstablishmentCancels() throws Exception {
        appointment = book(NEXT_WEEK);
        String path = "/api/v1/deposit-policies/" + unit;
        send(put(path), "{'noticeHours': 721}", ADMIN).andExpect(status().isBadRequest());
        // O atendimento é daqui a 8 dias, então 300 horas de antecedência já passaram.
        send(put(path), "{'noticeHours': 300}", ADMIN).andExpect(status().isOk());
        String first = JsonPath.read(
                deposit("PIX", "50")
                        .andExpect(jsonPath("$[0].cancellable").value(false))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$[0].id");
        changeStatus("CANCELLED", "CLIENT").andExpect(status().isOk());
        list().andExpect(jsonPath("$[0].status").value("KEPT"));
        credit().andExpect(jsonPath("$.balance").value(0));

        String exception = "/api/v1/deposits/" + first + "/credit";
        send(post(exception), "{'reason': 'Internação'}", new String[] {"payment:register", "sale:read"})
                .andExpect(status().isForbidden());
        send(post(exception), "{'reason': 'Internação'}", ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].settleReason").value("Internação"));
        send(post(exception), "{'reason': 'Internação'}", ADMIN).andExpect(status().isConflict());
        credit().andExpect(jsonPath("$.balance").value(50.0));

        appointment = book(NEXT_WEEK);
        deposit("PIX", "30").andExpect(status().isCreated());
        changeStatus("CANCELLED", "ESTABLISHMENT").andExpect(status().isOk());
        credit().andExpect(jsonPath("$.balance").value(80.0));
    }

    @Test
    void noShowKeepsTheDeposit() throws Exception {
        send(put("/api/v1/deposit-policies/" + unit), "{'noticeHours': 0}", ADMIN).andExpect(status().isOk());
        deposit("PIX", "50").andExpect(status().isCreated());
        changeStatus("NO_SHOW", null).andExpect(status().isOk());
        list().andExpect(jsonPath("$[0].status").value("KEPT"));
    }

    @Test
    void theRuleOfTheDayOfThePaymentPrevails() throws Exception {
        appointment = book(NEXT_WEEK);
        deposit("PIX", "50").andExpect(jsonPath("$[0].cancellable").value(true));
        send(put("/api/v1/deposit-policies/" + unit), "{'noticeHours': 300}", ADMIN).andExpect(status().isOk());
        list().andExpect(jsonPath("$[0].cancellable").value(true));
    }

    @Test
    void theSameRequestIsRegisteredOnce() throws Exception {
        String json = "{'appointmentId': '%s', 'requestId': '%s', 'method': 'PIX', 'amount': 50}"
                .formatted(appointment, UUID.randomUUID());
        List<Integer> statuses = inParallel(
                5, () -> send(post(DEPOSITS), json, ADMIN).andReturn().getResponse().getStatus());
        assertThat(statuses).containsOnly(201);
        list().andExpect(jsonPath("$", hasSize(1)));
        send(post(DEPOSITS), json.replace("50}", "51}"), ADMIN).andExpect(status().isConflict());
    }

    @Test
    void eachPermissionReachesOnlyItsUnit() throws Exception {
        String other = createUnit();
        String[] stranger = {"sale:read@" + other, "payment:register@" + other, "deposit-policy:manage@" + other};
        String json = "{'appointmentId': '%s', 'requestId': '%s', 'method': 'PIX', 'amount': 50}"
                .formatted(appointment, UUID.randomUUID());
        send(post(DEPOSITS), json, stranger).andExpect(status().isNotFound());
        send(get(DEPOSITS).param("appointmentId", appointment), stranger).andExpect(status().isNotFound());
        send(put("/api/v1/deposit-policies/" + unit), "{'noticeHours': 1}", stranger)
                .andExpect(status().isNotFound());
        send(get("/api/v1/deposit-policies"), stranger)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].noticeHours").value(24));
    }

    @Test
    void theDatabaseKeepsWhatWasReceived() throws Exception {
        deposit("PIX", "50").andExpect(status().isCreated());
        changeStatus("CANCELLED", "ESTABLISHMENT").andExpect(status().isOk());
        for (String sql : List.of(
                "UPDATE deposit SET amount = 1 WHERE client_id = ?::uuid",
                "DELETE FROM deposit WHERE client_id = ?::uuid",
                "UPDATE credit_entry SET amount = 1 WHERE client_id = ?::uuid",
                "DELETE FROM credit_entry WHERE client_id = ?::uuid")) {
            assertThatThrownBy(() -> jdbc.update(sql, client)).isInstanceOf(DataAccessException.class);
        }
    }

    private ResultActions deposit(String method, String amount) throws Exception {
        return send(
                post(DEPOSITS),
                "{'appointmentId': '%s', 'requestId': '%s', 'method': '%s', 'amount': %s}"
                        .formatted(appointment, UUID.randomUUID(), method, amount),
                ADMIN);
    }

    private ResultActions list() throws Exception {
        return send(get(DEPOSITS).param("appointmentId", appointment), ADMIN).andExpect(status().isOk());
    }

    private ResultActions credit() throws Exception {
        return send(get("/api/v1/clients/" + client + "/credit"), ADMIN).andExpect(status().isOk());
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

    private ResultActions changeStatus(String status, String cancelledBy) throws Exception {
        String cancellation =
                cancelledBy == null ? "" : ", 'reason': 'Imprevisto', 'cancelledBy': '%s'".formatted(cancelledBy);
        long version = jdbc.queryForObject(
                "SELECT version FROM appointment WHERE id = ?::uuid", Long.class, appointment);
        return send(
                put(APPOINTMENTS + "/" + appointment + "/status"),
                "{'version': %d, 'status': '%s'%s}".formatted(version, status, cancellation),
                ADMIN);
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
