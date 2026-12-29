package com.agendamentoestetica.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItems;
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
class PayableApiTests {

    private static final String[] ADMIN = {"ROLE_ADMIN", "unit:manage", "payable:manage"};
    private static final String PAYABLES = "/api/v1/payables";
    private static final String SUPPLIERS = "/api/v1/suppliers";
    private static final String CATEGORIES = "/api/v1/expense-categories";
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String actorId;
    private String unit;
    private String category;
    private String supplier;

    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unit = create("/api/v1/units", "{'name': '%s', 'timeZone': 'America/Sao_Paulo'}".formatted(unique("Unidade")));
        category = create(CATEGORIES, "{'name': '%s', 'kind': 'FIXED'}".formatted(unique("Limpeza")));
        supplier = create(SUPPLIERS, "{'name': '%s'}".formatted(unique("Distribuidora")));
    }

    @Test
    void startsWithTheUsualCategories() throws Exception {
        send(get(CATEGORIES), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItems("Aluguel", "Energia", "Água", "Internet", "Produtos")));
    }

    @Test
    void paysWithInterestReversesAndPaysAgain() throws Exception {
        String id = payable("100", TODAY.minusDays(2), "");
        send(get(PAYABLES + "/" + id), ADMIN)
                .andExpect(jsonPath("$.overdue").value(true))
                .andExpect(jsonPath("$.referenceMonth")
                        .value(YearMonth.from(TODAY.minusDays(2)).toString()))
                .andExpect(jsonPath("$.months").value(1))
                .andExpect(jsonPath("$.supplier.id").value(supplier));

        pay(id, "103.50", TODAY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.amount").value(100))
                .andExpect(jsonPath("$.payments[0].amount").value(103.5));
        pay(id, "103.50", TODAY).andExpect(status().isConflict());
        cancel(id, false).andExpect(status().isConflict());
        edit(id, "90").andExpect(status().isConflict());

        reverse(id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.payments[0].reversalReason").value("Boleto errado"));
        reverse(id).andExpect(status().isConflict());
        pay(id, "100", TODAY.minusDays(1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.payments.length()").value(2));

        assertThat(jdbc.queryForList(
                        "SELECT action FROM audit_log WHERE entity_id = ?::uuid ORDER BY id", String.class, id))
                .containsExactlyInAnyOrder(
                        "payable.created", "payable.paid", "payable.payment_reversed", "payable.paid");
    }

    @Test
    void repeatsEveryMonthKeepingTheDay() throws Exception {
        int year = TODAY.getYear() + 1;
        String first = payable(
                "2500", LocalDate.of(year, 1, 31), ", 'months': 4, 'referenceMonth': '%d-12'".formatted(year - 1));
        List<String> dueDates = JsonPath.read(body(list("")), "$.items[*].dueOn");
        assertThat(dueDates)
                .containsExactly(
                        year + "-01-31",
                        YearMonth.of(year, 2).atEndOfMonth().toString(),
                        year + "-03-31",
                        year + "-04-30");
        List<String> references = JsonPath.read(body(list("")), "$.items[*].referenceMonth");
        assertThat(references).containsExactly(year - 1 + "-12", year + "-01", year + "-02", year + "-03");

        String second = JsonPath.read(body(list("")), "$.items[1].id");
        String third = JsonPath.read(body(list("")), "$.items[2].id");
        pay(third, "2500", TODAY).andExpect(status().isCreated());
        cancel(second, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationReason").value("Contrato encerrado"));

        list("CANCELLED").andExpect(jsonPath("$.totalItems").value(2));
        list("PAID").andExpect(jsonPath("$.items[0].id").value(third));
        list("OPEN").andExpect(jsonPath("$.items[0].id").value(first)).andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void sumsWhatIsOverdueAndWhatIsNext() throws Exception {
        payable("10", TODAY.minusDays(1), "");
        payable("20", TODAY, "");
        payable("40", TODAY.plusDays(7), "");
        payable("80", TODAY.plusDays(8), "");
        payable("160", TODAY.plusDays(30), "");
        payable("320", TODAY.plusDays(31), "");
        pay(payable("640", TODAY, ""), "640", TODAY).andExpect(status().isCreated());
        cancel(payable("1280", TODAY, ""), false).andExpect(status().isOk());

        send(get(PAYABLES + "/summary").param("unitId", unit), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overdue").value(10))
                .andExpect(jsonPath("$.nextSevenDays").value(60))
                .andExpect(jsonPath("$.nextThirtyDays").value(300));
    }

    @Test
    void refusesWhatDoesNotMakeSense() throws Exception {
        pay(payable("100", TODAY, ""), "100", TODAY.plusDays(1)).andExpect(status().isBadRequest());
        String bad = "{'unitId': '%s', 'categoryId': '%s', 'description': 'Luz', 'amount': %s, 'dueOn': '%s'%s}";
        for (String json : List.of(
                bad.formatted(unit, category, "0", TODAY, ""),
                bad.formatted(unit, category, "1.234", TODAY, ""),
                bad.formatted(unit, category, "1", TODAY, ", 'months': 61"),
                bad.formatted(unit, category, "1", TODAY, ", 'referenceMonth': '2027-13'"),
                bad.formatted(unit, UUID.randomUUID(), "1", TODAY, ""),
                bad.formatted(unit, category, "1", TODAY, ", 'supplierId': '%s'".formatted(UUID.randomUUID())))) {
            send(post(PAYABLES), json, ADMIN).andExpect(status().isBadRequest());
        }

        String stale = payable("100", TODAY, "");
        edit(stale, "90").andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(90));
        edit(stale, "80").andExpect(status().isConflict());
    }

    @Test
    void inactiveCategoryAndSupplierStayOnlyWhereTheyWere() throws Exception {
        String id = payable("100", TODAY, "");
        send(
                        put(CATEGORIES + "/" + category),
                        "{'version': 0, 'name': '%s', 'kind': 'VARIABLE', 'active': false}".formatted(unique("Antiga")),
                        ADMIN)
                .andExpect(status().isOk());
        send(
                        put(SUPPLIERS + "/" + supplier),
                        "{'version': 0, 'name': '%s', 'active': false}".formatted(unique("Antigo")),
                        ADMIN)
                .andExpect(status().isOk());
        edit(id, "90").andExpect(status().isOk());
        send(post(PAYABLES), payableJson("100", TODAY, ""), ADMIN).andExpect(status().isBadRequest());
    }

    @Test
    void namesAreUniqueAndSupplierDataStaysOutOfTheAudit() throws Exception {
        String name = unique("Salão Sul");
        String id = create(
                SUPPLIERS,
                "{'name': '%s', 'document': '12.345.678/0001-90', 'phone': '11987654321', 'email': 'a@exemplo.com'}"
                        .formatted(name));
        send(post(SUPPLIERS), "{'name': '%s'}".formatted(name.toUpperCase()), ADMIN)
                .andExpect(status().isConflict());
        send(get(SUPPLIERS).param("search", "salao sul " + name.substring(10)), ADMIN)
                .andExpect(jsonPath("$.items[0].id").value(id))
                .andExpect(jsonPath("$.items[0].document").value("12345678000190"));
        send(get(SUPPLIERS).param("search", "12.345.678/0001"), ADMIN)
                .andExpect(jsonPath("$.items[0].document").value("12345678000190"));
        assertThat(jdbc.queryForObject(
                        "SELECT changes::text FROM audit_log WHERE entity_id = ?::uuid", String.class, id))
                .contains("document", "email")
                .doesNotContain("12345", "exemplo.com", "Salão");
        send(post(CATEGORIES), "{'name': 'ALUGUEL', 'kind': 'FIXED'}", ADMIN).andExpect(status().isConflict());
    }

    @Test
    void aManagerOnlyReachesTheirUnit() throws Exception {
        String id = payable("100", TODAY, "");
        String elsewhere = "payable:manage@" + UUID.randomUUID();
        String here = "payable:manage@" + unit;
        send(get(PAYABLES + "/" + id), here).andExpect(status().isOk());
        send(get(PAYABLES + "/" + id), elsewhere).andExpect(status().isNotFound());
        send(get(PAYABLES).param("unitId", unit), elsewhere).andExpect(jsonPath("$.totalItems").value(0));
        send(get(PAYABLES + "/summary").param("unitId", unit), elsewhere)
                .andExpect(jsonPath("$.nextSevenDays").value(0));
        send(post(PAYABLES), payableJson("1", TODAY, ""), new String[] {elsewhere}).andExpect(status().isNotFound());
        send(post(CATEGORIES), "{'name': 'Outra', 'kind': 'FIXED'}", new String[] {here})
                .andExpect(status().isForbidden());
        for (String path : List.of(PAYABLES, PAYABLES + "/summary", SUPPLIERS, CATEGORIES)) {
            send(get(path), "cash:operate").andExpect(status().isForbidden());
        }
    }

    @Test
    void theDatabaseProtectsWhatWasRecorded() throws Exception {
        String id = payable("100", TODAY, "");
        pay(id, "100", TODAY).andExpect(status().isCreated());
        for (String sql : List.of(
                "UPDATE payable SET amount = 1 WHERE id = ?::uuid",
                "UPDATE payable SET status = 'CANCELLED', cancellation_reason = 'x' WHERE id = ?::uuid",
                "DELETE FROM payable WHERE id = ?::uuid",
                "UPDATE payable_payment SET amount = 1 WHERE payable_id = ?::uuid",
                "DELETE FROM payable_payment WHERE payable_id = ?::uuid")) {
            assertThatThrownBy(() -> jdbc.update(sql, id)).as(sql).isInstanceOf(DataAccessException.class);
        }
    }

    private String payable(String amount, LocalDate dueOn, String more) throws Exception {
        return create(PAYABLES, payableJson(amount, dueOn, more));
    }

    private String payableJson(String amount, LocalDate dueOn, String more) {
        return """
                {'unitId': '%s', 'categoryId': '%s', 'supplierId': '%s', 'description': 'Conta', 'amount': %s,
                 'dueOn': '%s'%s}""".formatted(unit, category, supplier, amount, dueOn, more);
    }

    private ResultActions edit(String id, String amount) throws Exception {
        return send(put(PAYABLES + "/" + id), """
                {'version': 0, 'categoryId': '%s', 'supplierId': '%s', 'description': 'Conta', 'amount': %s,
                 'dueOn': '%s', 'referenceMonth': '2027-01'}""".formatted(category, supplier, amount, TODAY), ADMIN);
    }

    private ResultActions pay(String id, String amount, LocalDate paidOn) throws Exception {
        return send(
                post(PAYABLES + "/" + id + "/payment"),
                "{'method': 'BANK_SLIP', 'amount': %s, 'paidOn': '%s'}".formatted(amount, paidOn),
                ADMIN);
    }

    private ResultActions reverse(String id) throws Exception {
        return send(post(PAYABLES + "/" + id + "/payment/reversal"), "{'reason': 'Boleto errado'}", ADMIN);
    }

    private ResultActions cancel(String id, boolean includeFollowing) throws Exception {
        return send(
                post(PAYABLES + "/" + id + "/cancellation"),
                "{'reason': 'Contrato encerrado', 'includeFollowing': %s}".formatted(includeFollowing),
                ADMIN);
    }

    /** Sem situação, só as em aberto, que vêm pelo vencimento. */
    private ResultActions list(String status) throws Exception {
        return send(get(PAYABLES).param("unitId", unit).param("status", status.isEmpty() ? "OPEN" : status), ADMIN)
                .andExpect(status().isOk());
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private static String unique(String prefix) {
        return prefix + " " + UUID.randomUUID();
    }

    private String create(String path, String json) throws Exception {
        return JsonPath.read(body(send(post(path), json, ADMIN).andExpect(status().isCreated())), "$.id");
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
