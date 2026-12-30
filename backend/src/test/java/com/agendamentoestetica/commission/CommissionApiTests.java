package com.agendamentoestetica.commission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
class CommissionApiTests {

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
        "commission:manage"
    };
    private static final String COMMISSIONS = "/api/v1/commissions";
    private static final String RULES = "/api/v1/commission-rules";
    private static final String PAYOUTS = "/api/v1/commission-payouts";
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

    @Test
    void anEmployeeEarnsOnCompletionEvenIfTheClientNeverPays() throws Exception {
        arrive("EMPLOYEE");
        list().andExpect(jsonPath("$.totalItems").value(0));
        complete();
        list("SETTLED").andExpect(jsonPath("$.totalItems").value(0));
        list("PAYABLE")
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].source").value("SERVICE"))
                .andExpect(jsonPath("$.items[0].base").value(150.0))
                .andExpect(jsonPath("$.items[0].payable").value(60.0))
                .andExpect(jsonPath("$.items[0].waiting").value(0.0));
        list("NO_RULE").andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void withoutCommissionsNothingNewIsGeneratedAndWhatExistsStays() throws Exception {
        arrive("PARTNER");
        complete();
        String earlierUnit = unit;
        String earlierSale = sale;
        try {
            enableCommissions(false);
            arrive("EMPLOYEE");
            complete();
            list().andExpect(jsonPath("$.totalItems").value(0));
            // O que o parceiro já tinha gerado acompanha o pagamento da conta e pode ser pago.
            unit = earlierUnit;
            sale = earlierSale;
            pay("PIX", "230.50");
            totals().andExpect(jsonPath("$[0].payable").value(60.0));
        } finally {
            enableCommissions(true);
        }
    }

    @Test
    void aPartnerEarnsInProportionToWhatTheClientPaid() throws Exception {
        arrive("PARTNER");
        pay("PIX", "100");
        complete();
        // 60 x 100 / 230,50
        totals().andExpect(jsonPath("$[0].payable").value(26.03))
                .andExpect(jsonPath("$[0].waiting").value(33.97))
                .andExpect(jsonPath("$[0].withoutRule").value(1));
        pay("PIX", "130.50");
        totals().andExpect(jsonPath("$[0].payable").value(60.0)).andExpect(jsonPath("$[0].waiting").value(0.0));
    }

    @Test
    void aRefundAfterThePayoutIsDeductedFromAPartner() throws Exception {
        arrive("PARTNER");
        String payment = pay("PIX", "230.50");
        complete();
        payout("60").andExpect(status().isCreated());
        refund(payment, "230.50");
        list("PAYABLE").andExpect(jsonPath("$.items[0].payable").value(-60.0));
        payout("0.01").andExpect(status().isConflict());
        pay("PIX", "230.50");
        list("SETTLED").andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void aDiscountCountsUntilTheEmployeeIsPaid() throws Exception {
        arrive("EMPLOYEE");
        complete();
        discount("50");
        list("PAYABLE").andExpect(jsonPath("$.items[0].payable").value(40.0));
        String payout = JsonPath.read(body(payout("40").andExpect(status().isCreated())), "$.id");
        discount("100");
        list("SETTLED")
                .andExpect(jsonPath("$.items[0].base").value(50.0))
                .andExpect(jsonPath("$.items[0].amount").value(40.0));
        send(post(PAYOUTS + "/" + payout + "/reversal"), "{'reason': 'Dia errado'}", ADMIN)
                .andExpect(status().isOk());
        list("PAYABLE").andExpect(jsonPath("$.items[0].payable").value(20.0));
    }

    @Test
    void theMostSpecificRuleWinsAndIsCopied() throws Exception {
        arrive("EMPLOYEE");
        String byCategory = rule("'categoryId': '%s', 'type': 'PERCENT', 'value': 10".formatted(category));
        rule("'professionalId': '%s', 'type': 'FIXED', 'value': 7".formatted(ana));
        String exact = rule("'professionalId': '%s', 'serviceId': '%s', 'type': 'PERCENT', 'value': 50"
                .formatted(ana, facial));
        complete();
        String facialRow = "$.items[?(@.base == 150.0)]";
        String massageRow = "$.items[?(@.base == 80.5)]";
        list().andExpect(jsonPath(facialRow + ".source").value("PROFESSIONAL_SERVICE"))
                .andExpect(jsonPath(facialRow + ".amount").value(75.0))
                .andExpect(jsonPath(massageRow + ".source").value("PROFESSIONAL"))
                .andExpect(jsonPath(massageRow + ".amount").value(7.0));
        send(delete(RULES + "/" + exact), ADMIN).andExpect(status().isNoContent());
        send(put(RULES + "/" + byCategory), "{'version': 0, 'type': 'PERCENT', 'value': 99}", ADMIN)
                .andExpect(status().isOk());
        list().andExpect(jsonPath(facialRow + ".amount").value(75.0));
    }

    @Test
    void aCampaignWinsOnlyBetweenItsDates() throws Exception {
        arrive("EMPLOYEE");
        rule("'professionalId': '%s', 'serviceId': '%s', 'type': 'PERCENT', 'value': 50".formatted(ana, facial));
        String campaign = "'unitId': '" + unit + "', 'campaign': {'name': '%s', 'startsOn': '%s', 'endsOn': '%s'}, "
                + "'type': 'PERCENT', 'value': %s";
        rule(campaign.formatted("Passada", TODAY.minusDays(9), TODAY.minusDays(1), "90"));
        rule(campaign.formatted("Geral", TODAY, TODAY, "10"));
        rule(campaign.formatted("Do serviço", TODAY, TODAY, "20") + ", 'serviceId': '" + facial + "'");
        complete();
        list().andExpect(jsonPath("$.items[?(@.base == 150.0)].campaign").value("Do serviço"))
                .andExpect(jsonPath("$.items[?(@.base == 150.0)].amount").value(30.0))
                .andExpect(jsonPath("$.items[?(@.base == 80.5)].campaign").value("Geral"))
                .andExpect(jsonPath("$.items[?(@.base == 80.5)].amount").value(8.05));
    }

    @Test
    void aRuleCreatedLaterReachesOnlyWhoHadNone() throws Exception {
        arrive("EMPLOYEE");
        complete();
        String apply = "{'unitId': '%s'}".formatted(unit);
        send(post(COMMISSIONS + "/rule-application"), apply, ADMIN)
                .andExpect(jsonPath("$.applied").value(0))
                .andExpect(jsonPath("$.remaining").value(1));
        rule("'professionalId': '%s', 'type': 'PERCENT', 'value': 10".formatted(ana));
        send(post(COMMISSIONS + "/rule-application"), apply, ADMIN)
                .andExpect(jsonPath("$.applied").value(1))
                .andExpect(jsonPath("$.remaining").value(0));
        totals().andExpect(jsonPath("$[0].payable").value(68.05));
    }

    @Test
    void rulesAreValidated() throws Exception {
        arrive("EMPLOYEE");
        for (String invalid : List.of(
                "'type': 'PERCENT', 'value': 10",
                "'serviceId': '" + facial + "', 'type': 'PERCENT', 'value': 10",
                "'professionalId': '" + ana + "', 'categoryId': '" + category + "', 'type': 'PERCENT', 'value': 10",
                "'professionalId': '" + ana + "', 'type': 'PERCENT', 'value': 100.01",
                "'professionalId': '" + UUID.randomUUID() + "', 'type': 'PERCENT', 'value': 10",
                "'campaign': {'name': 'X', 'startsOn': '2026-02-02', 'endsOn': '2026-02-01'}, 'type': 'FIXED', "
                        + "'value': 1")) {
            send(post(RULES), "{" + invalid + "}", ADMIN).andExpect(status().isBadRequest());
        }
        String valid = "'professionalId': '%s', 'type': 'PERCENT', 'value': 10".formatted(ana);
        rule(valid);
        send(post(RULES), "{" + valid + "}", ADMIN).andExpect(status().isConflict());
        rule("'unitId': '" + unit + "', " + valid);
    }

    @Test
    void aPayoutHappensOnce() throws Exception {
        arrive("EMPLOYEE");
        complete();
        payout("59").andExpect(status().isConflict());
        List<Integer> statuses = inParallel(Collections.nCopies(
                5, () -> payout("60").andReturn().getResponse().getStatus()));
        assertThat(statuses).filteredOn(code -> code == 201).hasSize(1);
        assertThat(statuses).filteredOn(code -> code == 409).hasSize(4);
        String id = JsonPath.read(body(send(get(PAYOUTS).param("unitId", unit), ADMIN)), "$.items[0].id");
        send(get(PAYOUTS + "/" + id), ADMIN)
                .andExpect(jsonPath("$.payout.items").value(1))
                .andExpect(jsonPath("$.items[0].amount").value(60.0));
    }

    /** O pagamento e a conclusão ao mesmo tempo não podem deixar a comissão do parceiro para trás. */
    @Test
    void aPaymentDuringTheCompletionIsNotLost() throws Exception {
        arrive("PARTNER");
        inParallel(List.<Callable<Integer>>of(
                () -> changeStatus(1, "COMPLETED").andReturn().getResponse().getStatus(),
                () -> {
                    pay("PIX", "230.50");
                    return 0;
                }));
        totals().andExpect(jsonPath("$[0].payable").value(60.0));
    }

    @Test
    void accessDependsOnTheUnitAndTheProfessional() throws Exception {
        arrive("EMPLOYEE");
        complete();
        String[] own = {"commission:own"};
        send(get(COMMISSIONS), own).andExpect(jsonPath("$.totalItems").value(0));
        actorId = create(
                "/api/v1/users",
                "{'name': 'Ana', 'email': '%s@teste.local', 'roles': [{'role': 'PROFESSIONAL', 'unitId': '%s'}]}"
                        .formatted(UUID.randomUUID(), unit));
        jdbc.update("UPDATE professional SET user_id = ?::uuid WHERE id = ?::uuid", actorId, ana);
        send(get(COMMISSIONS), own).andExpect(jsonPath("$.totalItems").value(2));
        send(get(COMMISSIONS + "/summary").param("until", TODAY.toString()), own)
                .andExpect(jsonPath("$.length()").value(1));
        send(post(PAYOUTS), payoutJson("60"), own).andExpect(status().isForbidden());
        send(get(RULES), own).andExpect(status().isForbidden());

        String[] stranger = {"commission:manage@" + createUnit()};
        send(get(COMMISSIONS), stranger).andExpect(jsonPath("$.totalItems").value(0));
        send(post(PAYOUTS), payoutJson("60"), stranger).andExpect(status().isNotFound());
        send(post(RULES), "{'professionalId': '%s', 'type': 'FIXED', 'value': 1}".formatted(ana), stranger)
                .andExpect(status().isForbidden());
        send(get(COMMISSIONS), "sale:read").andExpect(status().isForbidden());
    }

    @Test
    void theDatabaseKeepsWhatWasRecorded() throws Exception {
        arrive("EMPLOYEE");
        complete();
        payout("60").andExpect(status().isCreated());
        for (String sql : List.of(
                "UPDATE commission SET value = 1 WHERE source IS NOT NULL AND unit_id = ?::uuid",
                "UPDATE commission SET bond = 'PARTNER' WHERE unit_id = ?::uuid",
                "DELETE FROM commission WHERE unit_id = ?::uuid",
                "UPDATE commission_payout SET amount = 1 WHERE unit_id = ?::uuid",
                "DELETE FROM commission_payout WHERE unit_id = ?::uuid",
                "DELETE FROM commission_payout_item WHERE payout_id = ?::uuid")) {
            assertThatThrownBy(() -> jdbc.update(sql, unit)).isInstanceOf(DataAccessException.class);
        }
    }

    private void enableCommissions(boolean enabled) throws Exception {
        send(put("/api/v1/company-settings"), "{'commissionsEnabled': %s}".formatted(enabled), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commissionsEnabled").value(enabled));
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

    private String rule(String fields) throws Exception {
        return create(RULES, "{" + fields + "}");
    }

    private ResultActions payout(String expected) throws Exception {
        return send(post(PAYOUTS), payoutJson(expected), ADMIN);
    }

    private String payoutJson(String expected) {
        return "{'unitId': '%s', 'professionalId': '%s', 'until': '%s', 'paidOn': '%s', 'expectedAmount': %s}"
                .formatted(unit, ana, TODAY, TODAY, expected);
    }

    private ResultActions totals() throws Exception {
        return send(get(COMMISSIONS + "/summary").param("unitId", unit).param("until", TODAY.toString()), ADMIN)
                .andExpect(status().isOk());
    }

    private ResultActions list() throws Exception {
        return send(get(COMMISSIONS).param("unitId", unit), ADMIN).andExpect(status().isOk());
    }

    private ResultActions list(String status) throws Exception {
        return send(get(COMMISSIONS).param("unitId", unit).param("status", status), ADMIN)
                .andExpect(status().isOk());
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
