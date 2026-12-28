package com.agendamentoestetica.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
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
import java.util.List;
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
class StockApiTests {

    private static final String[] ADMIN = {
        "ROLE_ADMIN",
        "appointment:read",
        "appointment:manage",
        "client:manage",
        "professional:manage",
        "catalog:manage",
        "unit:manage",
        "payable:manage",
        "stock:manage"
    };
    private static final String APPOINTMENTS = "/api/v1/appointments";
    private static final String STOCK = "/api/v1/stock";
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
    private String shelf;
    private String oil;
    private String acid;
    private int hour;

    /** Óleo em ml, sem validade. Ácido em unidades, com validade. */
    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unit = createUnit();
        category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        facial = createService("Facial", "150", "");
        massage = createService("Massagem", "80.50", "");
        ana = createProfessional("EMPLOYEE");
        String phone = "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
        client = create("/api/v1/clients", "{'name': 'Clara', 'phone': '%s'}".formatted(phone));
        shelf = create("/api/v1/product-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        oil = createProduct("Óleo", "MILLILITER", false);
        acid = createProduct("Ácido", "UNIT", true);
    }

    @Test
    void entriesChangeTheAverageCostAndExitsDoNot() throws Exception {
        enter(item(oil, "100", "50"));
        enter(item(oil, "300", "250"));
        stock(oil)
                .andExpect(jsonPath("$.quantity").value(400.0))
                .andExpect(jsonPath("$.averageCost").value(0.75))
                .andExpect(jsonPath("$.value").value(300.0));
        withdraw(oil, null, "LOSS", "40.5")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].cost").value(30.38));
        stock(oil)
                .andExpect(jsonPath("$.quantity").value(359.5))
                .andExpect(jsonPath("$.averageCost").value(0.75));
        withdraw(oil, null, "LOSS", "400")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("359,5 ml")));
        withdraw(oil, null, "ENTRY", "1").andExpect(status().is4xxClientError());
    }

    @Test
    void completingAVisitUsesTheLotThatExpiresFirstAndSkipsTheExpiredOnes() throws Exception {
        consume(facial, acid, "3");
        enter(lot(acid, "10", "100", "B", TODAY.plusDays(200)));
        enter(lot(acid, "2", "20", "A", TODAY.plusDays(20)));
        enter(lot(acid, "5", "50", "V", TODAY.plusDays(5)));
        jdbc.update("UPDATE stock_lot SET expires_on = ? WHERE code = 'V'", TODAY.minusDays(1));
        String visit = book(facial);
        arrive(visit);
        stock(acid).andExpect(jsonPath("$.quantity").value(17.0));
        complete(visit);
        stock(acid)
                .andExpect(jsonPath("$.quantity").value(14.0))
                .andExpect(jsonPath("$.lots.length()").value(2))
                .andExpect(jsonPath("$.lots[0].code").value("V"))
                .andExpect(jsonPath("$.lots[0].expired").value(true))
                .andExpect(jsonPath("$.lots[1].quantity").value(9.0))
                .andExpect(jsonPath("$.alerts[0]").value("EXPIRING"));
        movements("CONSUMPTION")
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].appointmentId").value(visit))
                .andExpect(jsonPath("$.items[0].serviceName", containsString("Facial")));
    }

    @Test
    void missingStockDoesNotBlockTheVisitAndTheNextEntryCoversIt() throws Exception {
        consume(facial, acid, "2");
        consume(massage, acid, "1");
        String visit = book(facial, massage, facial);
        arrive(visit);
        complete(visit);
        stock(acid)
                .andExpect(jsonPath("$.quantity").value(-5.0))
                .andExpect(jsonPath("$.value").value(0.0))
                .andExpect(jsonPath("$.alerts[0]").value("NEGATIVE"));
        send(get(STOCK).param("unitId", unit).param("alert", "NEGATIVE"), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1));
        enter(lot(acid, "12", "120", "A", TODAY.plusDays(90)));
        stock(acid)
                .andExpect(jsonPath("$.quantity").value(7.0))
                .andExpect(jsonPath("$.averageCost").value(10.0))
                .andExpect(jsonPath("$.lots[0].quantity").value(7.0))
                .andExpect(jsonPath("$.withoutLot").value(0.0));
    }

    @Test
    void aProductWithExpirationNeedsItOnEntryAndTheLotOnExit() throws Exception {
        tryToEnter(item(acid, "1", "10")).andExpect(status().is4xxClientError());
        tryToEnter(lot(acid, "1", "10", "A", TODAY.minusDays(1))).andExpect(status().is4xxClientError());
        enter(lot(acid, "4", "40", "A", TODAY.plusDays(60)));
        enter(lot(acid, "4", "40", "A", TODAY.plusDays(60)));
        String id = JsonPath.read(body(stock(acid).andExpect(jsonPath("$.lots.length()").value(1))), "$.lots[0].id");
        withdraw(acid, null, "LOSS", "1")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("lote")));
        withdraw(acid, id, "RETURN", "9").andExpect(status().isConflict());
        withdraw(acid, id, "RETURN", "8").andExpect(status().isCreated());
        stock(acid).andExpect(jsonPath("$.lots", hasSize(0)));
    }

    @Test
    void aCountRecordsTheDifferenceAndRefusesAnOldBalance() throws Exception {
        enter(item(oil, "100", "50"));
        count(oil, "90", "80").andExpect(status().isConflict());
        count(oil, "100", "80")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].quantity").value(-20.0))
                .andExpect(jsonPath("$[0].cost").value(10.0));
        count(oil, "80", "80").andExpect(status().isCreated()).andExpect(jsonPath("$[0].quantity").value(0.0));
        stock(oil).andExpect(jsonPath("$.quantity").value(80.0));
    }

    @Test
    void onlyTheLastEntryCanBeUndoneAndItRestoresTheCost() throws Exception {
        String first = enter(item(oil, "100", "50"));
        String second = enter(item(oil, "10", "500") + ", " + lot(acid, "3", "30", "A", TODAY.plusDays(60)));
        movements("ENTRY")
                .andExpect(jsonPath("$.items[0].reversible").value(true))
                .andExpect(jsonPath("$.items[2].reversible").value(false));
        reverse(first).andExpect(status().isConflict());
        reverse(second).andExpect(status().isOk());
        stock(oil)
                .andExpect(jsonPath("$.quantity").value(100.0))
                .andExpect(jsonPath("$.averageCost").value(0.5));
        stock(acid).andExpect(jsonPath("$.quantity").value(0.0)).andExpect(jsonPath("$.lots", hasSize(0)));
        reverse(second).andExpect(status().isConflict());
    }

    @Test
    void theMinimumIsPerUnit() throws Exception {
        String other = createUnit();
        send(put(STOCK + "/" + oil + "/minimum"), "{'unitId': '%s', 'minimum': 50}".formatted(unit), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alerts[0]").value("BELOW_MINIMUM"));
        summary(unit).andExpect(jsonPath("$.belowMinimum").value(1));
        summary(other).andExpect(jsonPath("$.belowMinimum").value(0));
        enter(item(oil, "50", "25"));
        summary(unit)
                .andExpect(jsonPath("$.belowMinimum").value(0))
                .andExpect(jsonPath("$.value").value(25.0));
    }

    @Test
    void repeatingARequestDoesNotEnterTwice() throws Exception {
        String request = entry(UUID.randomUUID().toString(), item(oil, "10", "5"));
        send(post("/api/v1/stock-entries"), request, ADMIN).andExpect(status().isCreated());
        send(post("/api/v1/stock-entries"), request, ADMIN).andExpect(status().isCreated());
        stock(oil).andExpect(jsonPath("$.quantity").value(10.0));
    }

    @Test
    void simultaneousExitsDoNotTakeTheSameProduct() throws Exception {
        enter(item(oil, "10", "5"));
        Callable<Integer> exit = () -> withdraw(oil, null, "INTERNAL_USE", "6")
                .andReturn()
                .getResponse()
                .getStatus();
        List<Integer> statuses = inParallel(List.of(exit, exit, exit));
        assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409);
        stock(oil).andExpect(jsonPath("$.quantity").value(4.0));
    }

    @Test
    void aProductWithStockKeepsItsMeasureAndCannotBeDeactivated() throws Exception {
        enter(item(oil, "10", "5"));
        update(oil, "GRAM", true).andExpect(status().isConflict());
        update(oil, "MILLILITER", false).andExpect(status().isConflict());
        count(oil, "10", "0").andExpect(status().isCreated());
        update(oil, "MILLILITER", false).andExpect(status().isOk());
        tryToEnter(item(oil, "1", "1")).andExpect(status().is4xxClientError());
        consumption(facial, oil, "1").andExpect(status().is4xxClientError());
    }

    @Test
    void theSupplierAppearsInTheHistory() throws Exception {
        String supplier = create("/api/v1/suppliers", "{'name': '%s'}".formatted(unique("Fornecedor")));
        send(
                        post("/api/v1/stock-entries"),
                        "{'requestId': '%s', 'unitId': '%s', 'supplierId': '%s', 'document': 'NF 12', 'items': [%s]}"
                                .formatted(UUID.randomUUID(), unit, supplier, item(oil, "1", "2")),
                        ADMIN)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].supplierName", containsString("Fornecedor")))
                .andExpect(jsonPath("$[0].document").value("NF 12"));
    }

    @Test
    void movementsCannotBeChangedOrDeleted() throws Exception {
        enter(item(oil, "10", "5"));
        assertThatThrownBy(() -> jdbc.update("UPDATE stock_movement SET quantity = 1"))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update("DELETE FROM stock_operation")).isInstanceOf(DataAccessException.class);
    }

    @Test
    void onlyWhoManagesTheStockOfTheUnitCanSeeIt() throws Exception {
        send(get(STOCK).param("unitId", unit), "ROLE_RECEPTIONIST", "sale:read").andExpect(status().isForbidden());
        send(get("/api/v1/products"), "ROLE_RECEPTIONIST", "sale:read").andExpect(status().isForbidden());
        send(get(STOCK).param("unitId", UUID.randomUUID().toString()), ADMIN).andExpect(status().isNotFound());
        String[] manager = {"stock:manage@" + createUnit()};
        send(get(STOCK).param("unitId", unit), manager).andExpect(status().isNotFound());
        send(get("/api/v1/stock-movements").param("unitId", unit), manager)
                .andExpect(jsonPath("$.totalItems").value(0));
        send(put("/api/v1/services/" + facial + "/products"), "{'items': []}", manager)
                .andExpect(status().isForbidden());
    }

    private String createProduct(String name, String measure, boolean tracksLots) throws Exception {
        return create(
                "/api/v1/products",
                "{'name': '%s', 'categoryId': '%s', 'measure': '%s', 'tracksLots': %s}"
                        .formatted(unique(name), shelf, measure, tracksLots));
    }

    private ResultActions update(String product, String measure, boolean active) throws Exception {
        return send(
                put("/api/v1/products/" + product),
                "{'version': 0, 'name': '%s', 'categoryId': '%s', 'measure': '%s', 'tracksLots': false, 'active': %s}"
                        .formatted(unique("Produto"), shelf, measure, active),
                ADMIN);
    }

    private static String item(String product, String quantity, String cost) {
        return "{'productId': '%s', 'quantity': %s, 'cost': %s}".formatted(product, quantity, cost);
    }

    private static String lot(String product, String quantity, String cost, String code, LocalDate expiresOn) {
        return "{'productId': '%s', 'quantity': %s, 'cost': %s, 'lotCode': '%s', 'expiresOn': '%s'}"
                .formatted(product, quantity, cost, code, expiresOn);
    }

    private String entry(String requestId, String items) {
        return "{'requestId': '%s', 'unitId': '%s', 'items': [%s]}".formatted(requestId, unit, items);
    }

    private ResultActions tryToEnter(String items) throws Exception {
        return send(post("/api/v1/stock-entries"), entry(UUID.randomUUID().toString(), items), ADMIN);
    }

    private String enter(String items) throws Exception {
        return JsonPath.read(body(tryToEnter(items).andExpect(status().isCreated())), "$[0].operationId");
    }

    private ResultActions withdraw(String product, String lot, String kind, String quantity) throws Exception {
        String request =
                "{'requestId': '%s', 'unitId': '%s', 'kind': '%s', 'productId': '%s', 'lotId': %s, 'quantity': %s, "
                        + "'reason': 'Frasco quebrado'}";
        return send(
                post("/api/v1/stock-exits"),
                request.formatted(
                        UUID.randomUUID(), unit, kind, product, lot == null ? "null" : "'" + lot + "'", quantity),
                ADMIN);
    }

    private ResultActions count(String product, String expected, String counted) throws Exception {
        return send(
                post("/api/v1/stock-counts"),
                "{'requestId': '%s', 'unitId': '%s', 'reason': 'Mensal', 'items': [%s]}"
                        .formatted(
                                UUID.randomUUID(),
                                unit,
                                "{'productId': '%s', 'expected': %s, 'counted': %s}"
                                        .formatted(product, expected, counted)),
                ADMIN);
    }

    private ResultActions reverse(String operation) throws Exception {
        return send(post("/api/v1/stock-entries/" + operation + "/reversal"), "{'reason': 'Engano'}", ADMIN);
    }

    private ResultActions consumption(String service, String product, String quantity) throws Exception {
        return send(
                put("/api/v1/services/" + service + "/products"),
                "{'items': [{'productId': '%s', 'quantity': %s}]}".formatted(product, quantity),
                ADMIN);
    }

    private void consume(String service, String product, String quantity) throws Exception {
        consumption(service, product, quantity)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].product.id").value(product));
    }

    private ResultActions stock(String product) throws Exception {
        return send(get(STOCK + "/" + product).param("unitId", unit), ADMIN).andExpect(status().isOk());
    }

    private ResultActions summary(String unitId) throws Exception {
        return send(get(STOCK + "/summary").param("unitId", unitId), ADMIN).andExpect(status().isOk());
    }

    private ResultActions movements(String kind) throws Exception {
        return send(get("/api/v1/stock-movements").param("unitId", unit).param("kind", kind), ADMIN)
                .andExpect(status().isOk());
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
