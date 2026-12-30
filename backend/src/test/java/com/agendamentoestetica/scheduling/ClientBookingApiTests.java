package com.agendamentoestetica.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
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
class ClientBookingApiTests {

    private static final String[] ADMIN = {
        "ROLE_ADMIN",
        "appointment:read",
        "appointment:manage",
        "client:read",
        "client:manage",
        "professional:read",
        "professional:manage",
        "catalog:read",
        "catalog:manage",
        "unit:manage",
        "online-booking:manage",
        "notification:read",
        "deposit-policy:manage",
        "package:manage",
        "package:sell",
        "sale:read",
        "payment:register",
        "cash:operate"
    };
    private static final String ME = "/api/v1/me";
    private static final String MINE = ME + "/appointments";
    private static final String STAFF = "/api/v1/appointments";
    private static final String SETTINGS = "/api/v1/online-booking-settings";
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate TODAY = LocalDate.now(ZONE);
    /** Longe o bastante para o prazo de 24 horas não chegar perto. */
    private static final LocalDate DAY = TODAY.plusDays(10);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String actorId;
    private String unit;
    private String facial;
    private String massage;
    private String ana;
    private String client;
    private String account;

    /** Ana faz os dois serviços, de uma hora, todos os dias, o dia inteiro. */
    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unit = create("/api/v1/units", """
                {'name': '%s', 'timeZone': 'America/Sao_Paulo', 'phone': '1130001000'}""".formatted(unique("Unidade")));
        String category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        facial = createService("Facial", category);
        massage = createService("Massagem", category);
        ana = create(
                "/api/v1/professionals",
                "{'name': 'Ana', 'bond': 'EMPLOYEE', 'unitIds': ['%s'], 'serviceIds': ['%s', '%s']}"
                        .formatted(unit, facial, massage));
        String periods = Stream.of(DayOfWeek.values())
                .map(day -> "{'day': '%s', 'startsAt': '00:00', 'endsAt': '23:59'}".formatted(day))
                .collect(Collectors.joining(", "));
        staff(
                        put("/api/v1/professionals/" + ana + "/schedule"),
                        "{'version': 0, 'unitId': '%s', 'periods': [%s]}".formatted(unit, periods))
                .andExpect(status().isOk());
        client = createClient("Clara");
        account = createAccount(client);
    }

    @Test
    void theClientSeesOnlyWhatIsOpenToThem() throws Exception {
        String hidden = createService("Avaliação interna", categoryOf(facial));
        staff(patch("/api/v1/services/" + hidden), "{'version': 0, 'onlineBooking': false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onlineBooking").value(false));
        staff(
                        patch("/api/v1/professionals/" + ana),
                        "{'version': 1, 'serviceIds': ['%s', '%s', '%s']}".formatted(facial, massage, hidden))
                .andExpect(status().isOk());

        String here = "$[?(@.unit.id == '%s')]".formatted(unit);
        own(get(ME + "/units"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(here + ".phone").value("1130001000"))
                .andExpect(jsonPath(here + ".onlineBooking").value(true))
                .andExpect(jsonPath(here + ".hasServices").value(true))
                .andExpect(jsonPath(here + ".noticeHours").value(24));
        own(get(ME + "/services").param("unitId", unit))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.id == '%s')].price".formatted(facial)).value(150.0))
                .andExpect(jsonPath("$[0].professionals[0].name").value("Ana"));
        own(post(MINE), booking(DAY, "10:00", hidden)).andExpect(status().isBadRequest());

        // A equipe não usa esta área, e o cliente não usa a da equipe.
        staff(get(MINE)).andExpect(status().isForbidden());
        for (String path : List.of("/units", "/balance", "/sales", "/packages")) {
            staff(get(ME + path)).andExpect(status().isForbidden());
        }
        own(get(STAFF)).andExpect(status().isForbidden());
        own(get(SETTINGS)).andExpect(status().isForbidden());
    }

    @Test
    void aUnitWhereNobodyHasWorkingHoursOffersNothing() throws Exception {
        String empty = create(
                "/api/v1/units", "{'name': '%s', 'timeZone': 'America/Sao_Paulo'}".formatted(unique("Unidade")));
        create(
                "/api/v1/professionals",
                "{'name': 'Bia', 'bond': 'EMPLOYEE', 'unitIds': ['%s'], 'serviceIds': ['%s']}"
                        .formatted(empty, facial));
        own(get(ME + "/units"))
                .andExpect(jsonPath("$[?(@.unit.id == '%s')].hasServices".formatted(empty))
                        .value(false));
        own(get(ME + "/services").param("unitId", empty))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void theRequestHoldsTheTimeUntilTheReceptionConfirms() throws Exception {
        String id = request(DAY, "10:00", facial);
        own(get(MINE + "/" + id))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.awaitingReply").value(true))
                .andExpect(jsonPath("$.totalPrice").value(150.0))
                .andExpect(jsonPath("$.changeableUntil").value(DAY.minusDays(1) + "T10:00"))
                .andExpect(jsonPath("$.cancellable").value(true))
                .andExpect(jsonPath("$.reschedulable").value(true));
        assertThat(slots(DAY)).contains("09:00", "11:00").doesNotContain("10:00", "10:30");
        assertThat(lastNotice()).startsWith("Recebemos seu pedido");

        staff(get(STAFF).param("unitId", unit).param("requested", "true"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(id))
                .andExpect(jsonPath("$.items[0].requestedAt").exists());
        changeStatus(id, "'CONFIRMED'").andExpect(status().isOk());
        staff(get(STAFF).param("unitId", unit).param("requested", "true"))
                .andExpect(jsonPath("$.totalItems").value(0));
        own(get(MINE + "/" + id))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.awaitingReply").value(false));
        assertThat(lastNotice()).contains("está confirmado");
    }

    @Test
    void reschedulingAConfirmedTimeAsksTheReceptionAgain() throws Exception {
        String id = request(DAY, "10:00", facial);
        changeStatus(id, "'CONFIRMED'").andExpect(status().isOk());

        // Trocar o serviço é outro pedido, e o mesmo horário não muda nada.
        reschedule(id, "11:00", massage).andExpect(status().isBadRequest());
        reschedule(id, "10:00", facial).andExpect(jsonPath("$.status").value("CONFIRMED"));
        reschedule(id, "10:30", facial)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.awaitingReply").value(true))
                .andExpect(jsonPath("$.startsAt").value(DAY + "T10:30"));
        assertThat(slots(DAY)).contains("09:30", "11:30").doesNotContain("10:00", "11:00");
        staff(get(STAFF + "/" + id))
                .andExpect(jsonPath("$.appointment.requestedAt").exists())
                .andExpect(jsonPath("$.history[2].type").value("RESCHEDULED"))
                .andExpect(jsonPath("$.history[2].actorName").value("Clara"));
        own(post(MINE + "/" + id + "/rescheduling"), change(0, DAY, "12:00", facial))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"));
    }

    @Test
    void afterTheDeadlineOnlyTheReceptionChangesTheTime() throws Exception {
        String near = staffBooks(client, TODAY.plusDays(1), "00:15");
        own(get(MINE + "/" + near))
                .andExpect(jsonPath("$.cancellable").value(false))
                .andExpect(jsonPath("$.reschedulable").value(false));
        cancel(near).andExpect(status().isConflict());
        reschedule(near, "10:00", facial).andExpect(status().isConflict());

        // O sinal já pago segue a regra do dia em que foi recebido, e não a nova.
        String later = staffBooks(client, TODAY.plusDays(3), "12:00");
        staff(put("/api/v1/deposit-policies/" + unit), "{'noticeHours': 240}").andExpect(status().isOk());
        own(get(MINE + "/" + later)).andExpect(jsonPath("$.cancellable").value(false));
        staff(put("/api/v1/deposit-policies/" + unit), "{'noticeHours': 48}").andExpect(status().isOk());
        staff(post("/api/v1/deposits"), """
                {'requestId': '%s', 'appointmentId': '%s', 'method': 'PIX', 'amount': 50}"""
                        .formatted(UUID.randomUUID(), later))
                .andExpect(status().isCreated());
        staff(put("/api/v1/deposit-policies/" + unit), "{'noticeHours': 240}").andExpect(status().isOk());
        own(get(ME + "/balance"))
                .andExpect(jsonPath("$.deposits[0].amount").value(50.0))
                .andExpect(jsonPath("$.deposits[0].appointmentId").value(later));
        cancel(later)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellation.cancelledBy").value("CLIENT"))
                .andExpect(jsonPath("$.cancellation.reason").doesNotExist());
        own(get(ME + "/balance"))
                .andExpect(jsonPath("$.credit").value(50.0))
                .andExpect(jsonPath("$.deposits.length()").value(0));
        staff(get(STAFF + "/" + later))
                .andExpect(jsonPath("$.history[1].cancelledBy").value("CLIENT"))
                .andExpect(jsonPath("$.history[1].reason").value("Cancelado pelo cliente no aplicativo"));
        own(get(MINE).param("upcoming", "false")).andExpect(jsonPath("$.items[0].id").value(later));
        own(get(MINE)).andExpect(jsonPath("$.items[0].id").value(near));
    }

    @Test
    void theClientReadsWhyTheUnitCancelled() throws Exception {
        String id = request(DAY, "10:00", facial);
        own(get(MINE + "/" + id)).andExpect(jsonPath("$.cancellation").doesNotExist());
        staff(put(STAFF + "/" + id + "/status"), """
                {'version': %d, 'status': 'CANCELLED', 'cancelledBy': 'ESTABLISHMENT', 'reason': 'Ana está doente'}"""
                        .formatted(versionOf(id)))
                .andExpect(status().isOk());
        own(get(MINE + "/" + id))
                .andExpect(jsonPath("$.cancellation.cancelledBy").value("ESTABLISHMENT"))
                .andExpect(jsonPath("$.cancellation.reason").value("Ana está doente"));
    }

    @Test
    void anotherPersonsAppointmentsDoNotExist() throws Exception {
        String id = request(DAY, "10:00", facial);
        String linked = createClient("Clara antiga");
        String old = staffBooks(linked, DAY, "15:00");
        own(get(MINE + "/" + old)).andExpect(status().isNotFound());
        link(linked, account, false);
        own(get(MINE + "/" + old)).andExpect(status().isOk());
        // Os cadastros ligados são da mesma pessoa, então os horários não se cruzam.
        own(post(MINE), booking(DAY, "15:00", facial)).andExpect(status().isConflict());

        account = createAccount(createClient("Outra"));
        own(get(MINE + "/" + id)).andExpect(status().isNotFound());
        cancel(id).andExpect(status().isNotFound());
        reschedule(id, "12:00", facial).andExpect(status().isNotFound());
        own(get(MINE)).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void theUnitDecidesWhenAndHowFarTheClientBooks() throws Exception {
        String path = SETTINGS + "/" + unit;
        staff(put(path), "{'enabled': true, 'leadHours': 0, 'daysAhead': 5}").andExpect(status().isOk());
        assertThat(slots(DAY)).isEmpty();
        own(post(MINE), booking(DAY, "10:00", facial)).andExpect(status().isBadRequest());
        staff(put(path), "{'enabled': true, 'leadHours': 168, 'daysAhead': 30}").andExpect(status().isOk());
        assertThat(slots(TODAY.plusDays(2))).isEmpty();
        own(post(MINE), booking(TODAY.plusDays(2), "10:00", facial)).andExpect(status().isBadRequest());
        own(post(MINE), booking(DAY, "10:05", facial)).andExpect(status().isBadRequest());
        String id = request(DAY, "10:00", facial);

        staff(put(path), "{'enabled': false, 'leadHours': 2, 'daysAhead': 30}").andExpect(status().isOk());
        own(post(MINE), booking(DAY, "14:00", facial)).andExpect(status().isConflict());
        reschedule(id, "12:00", facial).andExpect(status().isConflict());
        own(get(MINE + "/" + id))
                .andExpect(jsonPath("$.reschedulable").value(false))
                .andExpect(jsonPath("$.cancellable").value(true));
        cancel(id).andExpect(status().isOk());

        String[] stranger = {"online-booking:manage@" + UUID.randomUUID()};
        send(put(path), "{'enabled': true, 'leadHours': 2, 'daysAhead': 30}", actorId, stranger)
                .andExpect(status().isNotFound());
    }

    @Test
    void onePersonHoldsAtMostThreeRequests() throws Exception {
        List<Callable<Integer>> requests = IntStream.range(9, 17)
                .mapToObj("%02d:00"::formatted)
                .<Callable<Integer>>map(time -> () -> own(post(MINE), booking(DAY, time, facial))
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .toList();
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            List<Integer> statuses = pool.invokeAll(requests).stream()
                    .map(result -> result.resultNow())
                    .toList();
            assertThat(statuses).filteredOn(code -> code == 201).hasSize(3);
            assertThat(statuses).filteredOn(code -> code == 409).hasSize(5);
        }
    }

    @Test
    void theClientFollowsPaymentsAndPackages() throws Exception {
        String template = create("/api/v1/package-templates", """
                {'unitId': '%s', 'name': '%s', 'validityDays': 90,
                 'items': [{'serviceId': '%s', 'sessions': 5, 'price': 500}]}"""
                .formatted(unit, unique("Facial 5x"), facial));
        staff(post("/api/v1/client-packages"), """
                {'requestId': '%s', 'clientId': '%s', 'templateId': '%s'}"""
                        .formatted(UUID.randomUUID(), client, template))
                .andExpect(status().isCreated());
        own(get(ME + "/packages"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].remaining").value(5));
        own(get(ME + "/sales"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].balance").value(500.0))
                .andExpect(jsonPath("$.items[0].payments.length()").value(0));
        own(get(ME + "/balance"))
                .andExpect(jsonPath("$.due").value(500.0))
                .andExpect(jsonPath("$.credit").value(0));
        account = createAccount(createClient("Outra"));
        own(get(ME + "/packages")).andExpect(jsonPath("$.length()").value(0));
        own(get(ME + "/sales")).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void theClientChoosesTheWhatsappNotices() throws Exception {
        String path = ME + "/notice-setting";
        String linked = createClient("Clara antiga");
        link(linked, account, false);
        own(get(path)).andExpect(jsonPath("$.whatsapp").value(false)).andExpect(jsonPath("$.number").exists());
        own(put(path), "{'whatsapp': true}").andExpect(jsonPath("$.whatsapp").value(true));
        for (String id : List.of(client, linked)) {
            staff(get("/api/v1/clients/" + id)).andExpect(jsonPath("$.whatsappNotices").value(true));
        }
        own(put(path), "{'whatsapp': false}").andExpect(jsonPath("$.whatsapp").value(false));
        staff(get(path)).andExpect(status().isForbidden());
    }

    private String request(LocalDate day, String time, String service) throws Exception {
        return JsonPath.read(
                body(own(post(MINE), booking(day, time, service)).andExpect(status().isCreated())), "$.id");
    }

    private String booking(LocalDate day, String time, String service) {
        return "{'unitId': '%s', 'startsAt': '%sT%s', 'items': [{'serviceId': '%s', 'professionalId': '%s'}]}"
                .formatted(unit, day, time, service, ana);
    }

    private String change(int version, LocalDate day, String time, String service) {
        return "{'version': %d, 'startsAt': '%sT%s', 'items': [{'serviceId': '%s', 'professionalId': '%s'}]}"
                .formatted(version, day, time, service, ana);
    }

    private ResultActions reschedule(String id, String time, String service) throws Exception {
        return own(post(MINE + "/" + id + "/rescheduling"), change(versionOf(id), DAY, time, service));
    }

    private ResultActions cancel(String id) throws Exception {
        return own(post(MINE + "/" + id + "/cancellation"), "{'version': %d}".formatted(versionOf(id)));
    }

    private ResultActions changeStatus(String id, String newStatus) throws Exception {
        return staff(
                put(STAFF + "/" + id + "/status"),
                "{'version': %d, 'status': %s}".formatted(versionOf(id), newStatus));
    }

    private int versionOf(String id) {
        return jdbc.queryForObject("SELECT version FROM appointment WHERE id = ?::uuid", Integer.class, id);
    }

    private String staffBooks(String clientId, LocalDate day, String time) throws Exception {
        String json = booking(day, time, facial);
        return create(STAFF, json.replace("{'unitId'", "{'clientId': '%s', 'unitId'".formatted(clientId)));
    }

    /** Horas de início livres para o facial. */
    private List<String> slots(LocalDate day) throws Exception {
        List<String> starts = JsonPath.read(
                body(own(post(ME + "/availability"), """
                        {'unitId': '%s', 'date': '%s', 'items': [{'serviceId': '%s'}]}""".formatted(unit, day, facial))
                        .andExpect(status().isOk())),
                "$[*].startsAt");
        return starts.stream().map(start -> start.substring(11)).toList();
    }

    private String lastNotice() {
        return jdbc.queryForObject(
                "SELECT body FROM notification WHERE client_id = ?::uuid ORDER BY created_at DESC LIMIT 1",
                String.class,
                client);
    }

    private String createService(String name, String category) throws Exception {
        return create("/api/v1/services", """
                {'name': '%s', 'categoryId': '%s', 'durationMinutes': 60, 'price': 150}"""
                .formatted(unique(name), category));
    }

    private String categoryOf(String service) {
        return jdbc.queryForObject("SELECT category_id::text FROM service WHERE id = ?::uuid", String.class, service);
    }

    private String createClient(String name) throws Exception {
        String phone = "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
        return create("/api/v1/clients", "{'name': '%s', 'phone': '%s'}".formatted(name, phone));
    }

    /** O cadastro pelo aplicativo tem os próprios testes. Aqui basta a conta pronta. */
    private String createAccount(String clientId) {
        String id = UUID.randomUUID().toString();
        jdbc.update("""
                INSERT INTO app_user (id, name, email, active, version, created_at, updated_at)
                VALUES (?::uuid, 'Clara', ?, true, 0, now(), now())""", id, id + "@teste.local");
        link(clientId, id, true);
        return id;
    }

    private void link(String clientId, String userId, boolean main) {
        jdbc.update(
                "INSERT INTO client_account (client_id, user_id, main, linked_at) VALUES (?::uuid, ?::uuid, ?, now())",
                clientId,
                userId,
                main);
    }

    private static String unique(String prefix) {
        return prefix + " " + UUID.randomUUID();
    }

    private String create(String path, String json) throws Exception {
        return JsonPath.read(body(staff(post(path), json).andExpect(status().isCreated())), "$.id");
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private ResultActions staff(MockHttpServletRequestBuilder request) throws Exception {
        return send(request, "{}", actorId, ADMIN);
    }

    private ResultActions staff(MockHttpServletRequestBuilder request, String json) throws Exception {
        return send(request, json, actorId, ADMIN);
    }

    private ResultActions own(MockHttpServletRequestBuilder request) throws Exception {
        return own(request, "{}");
    }

    private ResultActions own(MockHttpServletRequestBuilder request, String json) throws Exception {
        return send(request, json, account, new String[] {"ROLE_CLIENT"});
    }

    /** Aspas simples deixam o JSON legível dentro do Java. */
    private ResultActions send(MockHttpServletRequestBuilder request, String json, String userId, String[] authorities)
            throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON)
                .content(json.replace('\'', '"'))
                .with(user(userId)
                        .authorities(Arrays.stream(authorities)
                                .map(SimpleGrantedAuthority::new)
                                .toList())));
    }
}
