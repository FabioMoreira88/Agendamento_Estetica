package com.agendamentoestetica.finance;

import static org.assertj.core.api.Assertions.assertThat;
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
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class CashFlowApiTests {

    private static final String[] ADMIN = {
        "ROLE_ADMIN",
        "appointment:read",
        "appointment:manage",
        "client:manage",
        "professional:manage",
        "catalog:manage",
        "unit:manage",
        "user:manage",
        "audit:read",
        "sale:read",
        "sale:discount",
        "payment:register",
        "payment:refund",
        "deposit-policy:manage",
        "cash:operate",
        "commission:manage",
        "card:manage",
        "payable:manage",
        "cash-flow:manage"
    };
    private static final String PAYOUTS = "/api/v1/commission-payouts";
    private static final String SALES = "/api/v1/sales";
    private static final String APPOINTMENTS = "/api/v1/appointments";
    private static final String BALANCES = "/api/v1/cash-flow/opening-balances";
    private static final String INDICATORS = "/api/v1/indicators";
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    private static final YearMonth THIS_MONTH = YearMonth.from(TODAY);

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
    private String appointment;
    private String sale;

    /** Conta de R$ 230,50: um facial de 150, com comissão de 40% no cadastro, e uma massagem de 80,50, sem comissão. */
    private void arrive(String bond) throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unit = createUnit();
        category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        facial = createService("Facial", "150", ", 'costs': {'commissionType': 'PERCENT', 'commissionValue': 40}");
        massage = createService("Massagem", "80.50", "");
        ana = create(
                "/api/v1/professionals",
                "{'name': 'Ana', 'bond': '%s', 'unitIds': ['%s'], 'serviceIds': ['%s', '%s']}"
                        .formatted(bond, unit, facial, massage));
        send(put("/api/v1/professionals/" + ana + "/schedule"), """
                {'version': 0, 'unitId': '%s', 'periods': [
                    {'day': '%s', 'startsAt': '00:00', 'endsAt': '23:59'}]}"""
                        .formatted(unit, TODAY.getDayOfWeek()), ADMIN)
                .andExpect(status().isOk());
        String phone = "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
        client = create("/api/v1/clients", "{'name': 'Clara', 'phone': '%s'}".formatted(phone));
        String item = "{'serviceId': '%s', 'professionalId': '" + ana + "'}";
        appointment = create(
                APPOINTMENTS,
                "{'unitId': '%s', 'clientId': '%s', 'startsAt': '%sT00:00', 'items': [%s, %s]}"
                        .formatted(unit, client, TODAY, item.formatted(facial), item.formatted(massage)));
        changeStatus(0, "IN_PROGRESS").andExpect(status().isOk());
        sale = JsonPath.read(body(send(get(SALES).param("appointmentId", appointment), ADMIN)), "$.items[0].id");
    }

    /**
     * Conta de R$ 210,50 depois do desconto, com R$ 90 em Pix já sem um estorno e R$ 60 no cartão, a 10% de taxa. A
     * comissão é 40% de R$ 130.
     */
    private void sell() throws Exception {
        arrive("EMPLOYEE");
        send(
                        put("/api/v1/card-terms/" + unit),
                        """
                        {'anticipated': false, 'rates': [
                            {'method': 'DEBIT_CARD', 'installments': 1, 'percent': 10, 'days': 30}]}""",
                        ADMIN)
                .andExpect(status().isOk());
        discount("20");
        refund(pay("PIX", "100"), "10");
        pay("DEBIT_CARD", "60");
        complete();
    }

    @Test
    void separatesWhatHappenedFromWhatIsExpected() throws Exception {
        sell();
        expense("Energia", "30", TODAY.minusDays(3), THIS_MONTH);
        payExpense(expense("Produtos", "20", TODAY, THIS_MONTH), "22", TODAY);

        flow(TODAY, TODAY.plusDays(40))
                .andExpect(jsonPath("$.openingBalance").doesNotExist())
                .andExpect(jsonPath("$.closingBalance").value(92))
                .andExpect(done("RECEIPTS", 100))
                .andExpect(done("REFUNDS", -10))
                .andExpect(done("EXPENSES", -22))
                .andExpect(expected("EXPENSES", -30))
                .andExpect(done("CARD_DEPOSITS", 0))
                .andExpect(expected("CARD_DEPOSITS", 54))
                .andExpect(jsonPath("$.days.length()").value(2))
                .andExpect(jsonPath("$.days[0].day").value(TODAY.toString()))
                .andExpect(jsonPath("$.days[0].received").value(100))
                .andExpect(jsonPath("$.days[0].paid").value(32))
                .andExpect(jsonPath("$.days[0].expectedOut").value(30))
                .andExpect(jsonPath("$.days[0].balance").value(38))
                .andExpect(jsonPath("$.days[1].expectedIn").value(54))
                .andExpect(jsonPath("$.days[1].balance").value(92))
                .andExpect(jsonPath("$.owedByClients").value(60.5))
                .andExpect(jsonPath("$.payableCommissions").value(52));

        payout("52").andExpect(status().isCreated());
        flow(TODAY, TODAY)
                .andExpect(done("COMMISSIONS", -52))
                .andExpect(jsonPath("$.payableCommissions").value(0));
        // Nada do que está em aberto cai no passado.
        flow(TODAY.minusDays(10), TODAY.minusDays(1)).andExpect(jsonPath("$.days.length()").value(0));
    }

    @Test
    void cardMoneyEntersWhenItIsSettledAndSupplyIsNotIncome() throws Exception {
        sell();
        send(post("/api/v1/cash-sessions"), "{'unitId': '%s', 'openingAmount': 50}".formatted(unit), ADMIN)
                .andExpect(status().isCreated());
        String session = jdbc.queryForObject(
                "SELECT id::text FROM cash_session WHERE unit_id = ?::uuid", String.class, unit);
        send(
                        post("/api/v1/cash-sessions/" + session + "/movements"),
                        "{'requestId': '%s', 'type': 'SUPPLY', 'amount': 500, 'reason': 'Troco'}"
                                .formatted(UUID.randomUUID()),
                        ADMIN)
                .andExpect(status().isCreated());
        String receivable = JsonPath.read(
                body(send(get("/api/v1/card-receivables").param("unitId", unit), ADMIN)), "$.items[0].id");
        create(
                "/api/v1/card-settlements",
                """
                {'receivableIds': ['%s'], 'receivedOn': '%s', 'receivedAmount': 50,
                 'differenceReason': 'Aluguel da maquininha'}""".formatted(receivable, TODAY));

        flow(TODAY, TODAY.plusDays(40))
                .andExpect(done("RECEIPTS", 100))
                .andExpect(done("CARD_DEPOSITS", 50))
                .andExpect(expected("CARD_DEPOSITS", 0));
        // Os R$ 4 que faltaram contam junto com os R$ 6 de taxa.
        indicators().andExpect(jsonPath("$.cardFees").value(10));
    }

    @Test
    void theInformedBalanceReachesOtherDays() throws Exception {
        sell();
        payExpense(expense("Energia", "5", TODAY.minusDays(1), THIS_MONTH), "5", TODAY.minusDays(1));
        changeBalance("-20.50", TODAY.plusDays(1)).andExpect(status().isBadRequest());
        changeBalance("1000", TODAY).andExpect(status().isOk());

        flow(TODAY, TODAY)
                .andExpect(jsonPath("$.openingBalance").value(1000))
                .andExpect(jsonPath("$.closingBalance").value(1090));
        flow(TODAY.minusDays(1), TODAY)
                .andExpect(jsonPath("$.openingBalance").value(1005))
                .andExpect(jsonPath("$.closingBalance").value(1090));
        flow(TODAY.plusDays(1), TODAY.plusDays(40))
                .andExpect(jsonPath("$.openingBalance").value(1090))
                .andExpect(jsonPath("$.closingBalance").value(1144));
        send(get("/api/v1/cash-flow/opening-balances"), "cash-flow:manage@" + unit)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].amount").value(1000));
    }

    @Test
    void showsTheResultOfTheMonth() throws Exception {
        sell();
        expense("Energia", "30", TODAY, THIS_MONTH);
        expense("Aluguel", "900", TODAY, THIS_MONTH.plusMonths(1));
        payExpense(expense("Produtos", "20", TODAY, THIS_MONTH), "22", TODAY);
        String cancelled = expense("Produtos", "700", TODAY, THIS_MONTH);
        send(
                        post("/api/v1/payables/" + cancelled + "/cancellation"),
                        "{'reason': 'Engano', 'includeFollowing': false}",
                        ADMIN)
                .andExpect(status().isOk());

        indicators()
                .andExpect(jsonPath("$.grossRevenue").value(230.5))
                .andExpect(jsonPath("$.discounts").value(20))
                .andExpect(jsonPath("$.netRevenue").value(210.5))
                .andExpect(jsonPath("$.cardFees").value(6))
                .andExpect(jsonPath("$.commissions").value(52))
                .andExpect(jsonPath("$.variableExpenses").value(22))
                .andExpect(jsonPath("$.contributionMargin").value(130.5))
                .andExpect(jsonPath("$.contributionMarginPercent").value(62))
                .andExpect(jsonPath("$.fixedExpenses").value(30))
                .andExpect(jsonPath("$.operatingProfit").value(100.5))
                .andExpect(jsonPath("$.operatingProfitPercent").value(47.7));
        send(get(INDICATORS).param("unitId", unit).param("month", "2020-01"), ADMIN)
                .andExpect(jsonPath("$.netRevenue").value(0))
                .andExpect(jsonPath("$.contributionMarginPercent").doesNotExist());
    }

    @Test
    void refusesInvalidPeriodsAndOtherUnits() throws Exception {
        sell();
        for (LocalDate to : List.of(TODAY.minusDays(1), TODAY.plusDays(366))) {
            send(period(TODAY, to), ADMIN).andExpect(status().isBadRequest());
        }
        send(get(INDICATORS).param("month", "2027-13"), ADMIN).andExpect(status().isBadRequest());
        String elsewhere = "cash-flow:manage@" + UUID.randomUUID();
        send(period(TODAY, TODAY), elsewhere).andExpect(status().isNotFound());
        send(get(INDICATORS).param("unitId", unit).param("month", "2027-01"), elsewhere)
                .andExpect(status().isNotFound());
        send(put(BALANCES + "/" + unit), "{'amount': 1, 'asOf': '%s'}".formatted(TODAY), new String[] {elsewhere})
                .andExpect(status().isNotFound());
        send(period(TODAY, TODAY), "cash:operate").andExpect(status().isForbidden());
        send(get(BALANCES), "payable:manage").andExpect(status().isForbidden());
    }

    private MockHttpServletRequestBuilder period(LocalDate from, LocalDate to) {
        return get("/api/v1/cash-flow")
                .param("unitId", unit)
                .param("from", from.toString())
                .param("to", to.toString());
    }

    private ResultActions flow(LocalDate from, LocalDate to) throws Exception {
        return send(period(from, to), ADMIN).andExpect(status().isOk());
    }

    private ResultActions indicators() throws Exception {
        return send(get(INDICATORS).param("unitId", unit).param("month", THIS_MONTH.toString()), ADMIN)
                .andExpect(status().isOk());
    }

    private ResultActions changeBalance(String amount, LocalDate asOf) throws Exception {
        return send(put(BALANCES + "/" + unit), "{'amount': %s, 'asOf': '%s'}".formatted(amount, asOf), ADMIN);
    }

    private static ResultMatcher done(String category, int amount) {
        return total(category, "done", amount);
    }

    private static ResultMatcher expected(String category, int amount) {
        return total(category, "expected", amount);
    }

    private static ResultMatcher total(String category, String field, int amount) {
        return result -> {
            List<Number> found = JsonPath.read(
                    result.getResponse().getContentAsString(),
                    "$.totals[?(@.category == '%s')].%s".formatted(category, field));
            assertThat(found.getFirst().doubleValue())
                    .as(category + " " + field)
                    .isEqualTo(amount);
        };
    }

    /** Devolve o id da conta. */
    private String expense(String category, String amount, LocalDate dueOn, YearMonth month) throws Exception {
        String categoryId = jdbc.queryForObject(
                "SELECT id::text FROM expense_category WHERE name = ?::citext", String.class, category);
        return create(
                "/api/v1/payables",
                """
                {'unitId': '%s', 'categoryId': '%s', 'description': '%s', 'amount': %s, 'dueOn': '%s',
                 'referenceMonth': '%s'}""".formatted(unit, categoryId, category, amount, dueOn, month));
    }

    private void payExpense(String id, String amount, LocalDate paidOn) throws Exception {
        send(
                        post("/api/v1/payables/" + id + "/payment"),
                        "{'method': 'PIX', 'amount': %s, 'paidOn': '%s'}".formatted(amount, paidOn),
                        ADMIN)
                .andExpect(status().isCreated());
    }

    private void complete() throws Exception {
        changeStatus(1, "COMPLETED").andExpect(status().isOk());
    }

    private ResultActions changeStatus(int version, String status) throws Exception {
        return send(
                put(APPOINTMENTS + "/" + appointment + "/status"),
                "{'version': %d, 'status': '%s'}".formatted(version, status),
                ADMIN);
    }

    /** Desconto no facial. */
    private void discount(String amount) throws Exception {
        String details = body(send(get(SALES + "/" + sale), ADMIN));
        send(
                        put(SALES + "/" + sale + "/discounts"),
                        "{'version': %s, 'discounts': [{'itemId': '%s', 'amount': %s}], 'reason': 'Cortesia'}"
                                .formatted(
                                        JsonPath.read(details, "$.sale.version").toString(),
                                        JsonPath.read(details, "$.items[0].id"),
                                        amount),
                        ADMIN)
                .andExpect(status().isOk());
    }

    private ResultActions payout(String expected) throws Exception {
        return send(post(PAYOUTS), payoutJson(expected), ADMIN);
    }

    private String payoutJson(String expected) {
        return "{'unitId': '%s', 'professionalId': '%s', 'until': '%s', 'paidOn': '%s', 'expectedAmount': %s}"
                .formatted(unit, ana, TODAY, TODAY, expected);
    }

    private void refund(String payment, String amount) throws Exception {
        send(
                        post(SALES + "/" + sale + "/payments/" + payment + "/refunds"),
                        "{'requestId': '%s', 'amount': %s, 'reason': 'Engano'}".formatted(UUID.randomUUID(), amount),
                        ADMIN)
                .andExpect(status().isCreated());
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    /** Devolve o id do pagamento. */
    private String pay(String method, String amount) throws Exception {
        List<String> payments = JsonPath.read(
                body(send(
                                post(SALES + "/" + sale + "/payments"),
                                "{'requestId': '%s', 'method': '%s', 'amount': %s}"
                                        .formatted(UUID.randomUUID(), method, amount),
                                ADMIN)
                        .andExpect(status().isCreated())),
                "$.payments[*].id");
        return payments.getLast();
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
