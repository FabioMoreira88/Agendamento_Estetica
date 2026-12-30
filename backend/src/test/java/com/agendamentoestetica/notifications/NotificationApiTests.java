package com.agendamentoestetica.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.agendamentoestetica.notifications.service.DeliveryDispatcher;
import com.agendamentoestetica.notifications.service.NotificationPlanner;
import com.icegreen.greenmail.util.GreenMail;
import com.jayway.jsonpath.JsonPath;
import jakarta.mail.internet.MimeMessage;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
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
class NotificationApiTests {

    private static final String[] ADMIN = {
        "ROLE_ADMIN",
        "appointment:read",
        "appointment:manage",
        "client:manage",
        "professional:manage",
        "catalog:manage",
        "unit:manage",
        "sale:read",
        "payment:register",
        "cash:operate",
        "package:sell",
        "package:manage",
        "notification:read",
        "notification:manage"
    };
    private static final String NOTIFICATIONS = "/api/v1/notifications";
    private static final String SETTINGS = "/api/v1/notification-settings";
    private static final String APPOINTMENTS = "/api/v1/appointments";
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate TODAY = LocalDate.now(ZONE);
    /** O atendimento é daqui a três dias, às 14h. */
    private static final LocalDate DAY = TODAY.plusDays(3);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private NotificationPlanner planner;

    @Autowired
    private DeliveryDispatcher dispatcher;

    @Autowired
    private GreenMail mailServer;

    private String actorId;
    private String unit;
    private String unitName;
    private String service;
    private String ana;
    private String client;
    private String address;

    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unitName = unique("Unidade");
        unit = createUnit(unitName);
        String category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        service = create(
                "/api/v1/services",
                "{'name': '%s', 'categoryId': '%s', 'durationMinutes': 60, 'price': 150}"
                        .formatted(unique("Peeling"), category));
        ana = create(
                "/api/v1/professionals",
                "{'name': 'Ana', 'bond': 'EMPLOYEE', 'unitIds': ['%s'], 'serviceIds': ['%s']}"
                        .formatted(unit, service));
        String periods = List.of(TODAY, DAY).stream()
                .map(day -> "{'day': '%s', 'startsAt': '00:00', 'endsAt': '23:59'}".formatted(day.getDayOfWeek()))
                .reduce((first, second) -> first + ", " + second)
                .orElseThrow();
        send(
                        put("/api/v1/professionals/" + ana + "/schedule"),
                        "{'version': 0, 'unitId': '%s', 'periods': [%s]}".formatted(unit, periods),
                        ADMIN)
                .andExpect(status().isOk());
        address = "clara-" + UUID.randomUUID() + "@teste.local";
        client = createClient(address);
        if (!mailServer.isRunning()) {
            mailServer.start();
        }
        configure(true, 24, 7, "").andExpect(status().isOk());
    }

    @Test
    void eachChangeOfTheTimeIsToldOnceByEmail() throws Exception {
        String visit = book(DAY, 14);
        dispatcher.dispatch(100);
        dispatcher.dispatch(100);
        MimeMessage mail = received().getFirst();
        assertThat(received()).hasSize(1);
        assertThat(mail.getSubject()).isEqualTo("Horário marcado");
        assertThat(mail.getFrom()[0].toString()).contains("avisos@teste.local");
        String text = mail.getContent().toString();
        assertThat(text).contains("Olá, Clara.").contains(unitName).contains("às 14:00").doesNotContain("Peeling");
        list().andExpect(jsonPath("$.items[0].type").value("APPOINTMENT_BOOKED"))
                .andExpect(jsonPath("$.items[0].deliveries[0].status").value("SENT"))
                .andExpect(jsonPath("$.items[0].deliveries[0].attempts[0].result").value("SENT"));

        changeStatus(visit, "'CONFIRMED'").andExpect(status().isOk());
        reschedule(visit, 16).andExpect(status().isOk());
        reschedule(visit, 14).andExpect(status().isOk());
        reschedule(visit, 16).andExpect(status().isOk());
        dispatcher.dispatch(100);
        // As mudanças que ainda não tinham saído dão lugar à última.
        assertThat(received()).hasSize(2);
        assertThat(received().getLast().getContent().toString()).contains("mudou").contains("às 16:00");
        list().andExpect(jsonPath("$.totalItems").value(5))
                .andExpect(jsonPath("$.items[1].deliveries[0].skipReason").value("SUPERSEDED"));

        changeStatus(visit, "'CANCELLED', 'cancelledBy': 'CLIENT', 'reason': 'Viagem'").andExpect(status().isOk());
        dispatcher.dispatch(100);
        assertThat(received()).hasSize(3);
        assertThat(received().getLast().getSubject()).isEqualTo("Horário cancelado");
    }

    @Test
    void changingOnlyTheNotesTellsNothing() throws Exception {
        String visit = book(DAY, 14);
        send(patch(APPOINTMENTS + "/" + visit), "{'version': 0, 'notes': 'Prefere a sala azul'}", ADMIN)
                .andExpect(status().isOk());
        list().andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void theReminderIsCreatedOnceAtTheChosenTime() throws Exception {
        String visit = book(DAY, 14);
        planner.plan(UUID.fromString(unit), at(DAY.minusDays(1), 13));
        list("APPOINTMENT_REMINDER").andExpect(jsonPath("$.totalItems").value(0));
        for (int hour = 14; hour < 17; hour++) {
            planner.plan(UUID.fromString(unit), at(DAY.minusDays(1), hour));
        }
        list("APPOINTMENT_REMINDER")
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].body", containsString("às 14:00")));
        // Cancelado antes de o lembrete sair: ele não é mais enviado.
        changeStatus(visit, "'CANCELLED', 'cancelledBy': 'CLIENT', 'reason': 'Viagem'").andExpect(status().isOk());
        list("APPOINTMENT_REMINDER")
                .andExpect(jsonPath("$.items[0].deliveries[0].skipReason").value("SUPERSEDED"));
        planner.plan(UUID.fromString(unit), at(DAY, 9));
        list("APPOINTMENT_REMINDER").andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void whoJustBookedIsNotReminded() throws Exception {
        configure(true, 168, 7, "").andExpect(status().isOk());
        book(DAY, 14);
        planner.plan(UUID.fromString(unit), at(DAY.minusDays(1), 14));
        list("APPOINTMENT_REMINDER").andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void paymentsAreThankedAndDebtsRememberedOnce() throws Exception {
        String visit = book(TODAY, 0);
        changeStatus(visit, "'IN_PROGRESS'").andExpect(status().isOk());
        String sale = JsonPath.read(
                body(send(get("/api/v1/sales").param("appointmentId", visit), ADMIN)), "$.items[0].id");
        UUID request = UUID.randomUUID();
        for (int attempt = 0; attempt < 2; attempt++) {
            pay(sale, request, "50");
        }
        list("PAYMENT_RECEIVED")
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].body", containsString("R$ 50,00")));

        planner.plan(UUID.fromString(unit), at(TODAY, 19));
        list("PAYMENT_PENDING").andExpect(jsonPath("$.totalItems").value(0));
        planner.plan(UUID.fromString(unit), at(TODAY.plusDays(1), 7));
        list("PAYMENT_PENDING").andExpect(jsonPath("$.totalItems").value(0));
        planner.plan(UUID.fromString(unit), at(TODAY.plusDays(1), 9));
        planner.plan(UUID.fromString(unit), at(TODAY.plusDays(2), 9));
        list("PAYMENT_PENDING")
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].body", containsString("R$ 100,00")));
        pay(sale, UUID.randomUUID(), "100");
        list("PAYMENT_PENDING").andExpect(jsonPath("$.items[0].deliveries[0].skipReason").value("SUPERSEDED"));
    }

    @Test
    void anExpiringPackageIsRememberedAndAgainAfterAnExtension() throws Exception {
        String template = create(
                "/api/v1/package-templates",
                ("{'unitId': '%s', 'name': '%s', 'validityDays': 30, "
                                + "'items': [{'serviceId': '%s', 'sessions': 3, 'price': 300}]}")
                        .formatted(unit, unique("Pacote"), service));
        String sold = JsonPath.read(
                body(send(
                                post("/api/v1/client-packages"),
                                "{'requestId': '%s', 'clientId': '%s', 'templateId': '%s'}"
                                        .formatted(UUID.randomUUID(), client, template),
                                ADMIN)
                        .andExpect(status().isCreated())),
                "$.clientPackage.id");
        planner.plan(UUID.fromString(unit), at(TODAY.plusDays(22), 9));
        list("PACKAGE_EXPIRING").andExpect(jsonPath("$.totalItems").value(0));
        planner.plan(UUID.fromString(unit), at(TODAY.plusDays(23), 9));
        planner.plan(UUID.fromString(unit), at(TODAY.plusDays(24), 9));
        list("PACKAGE_EXPIRING")
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].body", containsString("3 sessões")));
        send(
                        post("/api/v1/client-packages/" + sold + "/extension"),
                        "{'version': 0, 'expiresOn': '%s', 'reason': 'Viagem'}".formatted(TODAY.plusDays(60)),
                        ADMIN)
                .andExpect(status().isOk());
        planner.plan(UUID.fromString(unit), at(TODAY.plusDays(55), 9));
        list("PACKAGE_EXPIRING").andExpect(jsonPath("$.totalItems").value(2));
    }

    @Test
    void whatIsTurnedOffOrHasNoAddressIsRecordedWithoutBeingSent() throws Exception {
        configure(false, 24, 7, "'APPOINTMENT_CONFIRMED'").andExpect(status().isOk());
        String visit = book(DAY, 14);
        list().andExpect(jsonPath("$.items[0].deliveries[0].skipReason").value("CHANNEL_OFF"));
        changeStatus(visit, "'CONFIRMED'").andExpect(status().isOk());
        list().andExpect(jsonPath("$.totalItems").value(1));

        configure(true, 24, 7, "").andExpect(status().isOk());
        client = createClient(null);
        book(DAY, 17);
        list().andExpect(jsonPath("$.items[0].deliveries[0].skipReason").value("NO_ADDRESS"));
        dispatcher.dispatch(100);
        assertThat(received()).isEmpty();
    }

    @Test
    void aFailureIsTriedAgainAndThenWaitsForSomeone() throws Exception {
        mailServer.stop();
        book(DAY, 14);
        String id = null;
        for (int attempt = 1; attempt <= 5; attempt++) {
            dispatcher.dispatch(100);
            ResultActions listed = list().andExpect(jsonPath("$.items[0].deliveries[0].attempts.length()")
                    .value(attempt));
            listed.andExpect(jsonPath("$.items[0].deliveries[0].status").value(attempt < 5 ? "PENDING" : "FAILED"));
            id = JsonPath.read(body(listed), "$.items[0].id");
            jdbc.update(
                    "UPDATE notification_delivery SET next_try_at = now() "
                            + "WHERE status = 'PENDING' AND notification_id = ?::uuid",
                    id);
        }
        send(get(NOTIFICATIONS).param("unitId", unit).param("status", "FAILED"), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].deliveries[0].retryable").value(true));
        String[] desk = {"notification:read@" + unit};
        send(post(NOTIFICATIONS + "/" + id + "/retry"), desk).andExpect(status().isForbidden());
        mailServer.start();
        send(post(NOTIFICATIONS + "/" + id + "/retry"), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveries[0].status").value("PENDING"));
        dispatcher.dispatch(100);
        list().andExpect(jsonPath("$.items[0].deliveries[0].status").value("SENT"))
                .andExpect(jsonPath("$.items[0].deliveries[0].attempts.length()").value(6));
        send(post(NOTIFICATIONS + "/" + id + "/retry"), ADMIN).andExpect(status().isConflict());
    }

    @Test
    void anOldNoticeAndAnInterruptedOneAreNotSent() throws Exception {
        book(DAY, 14);
        jdbc.update("UPDATE notification SET valid_until = now() WHERE unit_id = ?::uuid", unit);
        dispatcher.dispatch(100);
        list().andExpect(jsonPath("$.items[0].deliveries[0].skipReason").value("EXPIRED"));

        book(DAY, 17);
        jdbc.update("""
                UPDATE notification_delivery SET status = 'SENDING', next_try_at = NULL,
                    claimed_at = now() - interval '11 minutes'
                WHERE status = 'PENDING'
                    AND notification_id IN (SELECT id FROM notification WHERE unit_id = ?::uuid)""",
                unit);
        dispatcher.dispatch(100);
        list().andExpect(jsonPath("$.items[0].deliveries[0].status").value("FAILED"))
                .andExpect(jsonPath("$.items[0].deliveries[0].attempts[0].result").value("INTERRUPTED"));
        assertThat(received()).isEmpty();
    }

    @Test
    void twoServersNeverSendTheSameNotice() throws Exception {
        for (int hour = 8; hour < 16; hour++) {
            book(DAY, hour);
        }
        Callable<Void> dispatch = () -> {
            dispatcher.dispatch(100);
            return null;
        };
        try (ExecutorService executor = Executors.newFixedThreadPool(4)) {
            for (var future : executor.invokeAll(List.of(dispatch, dispatch, dispatch, dispatch))) {
                future.get();
            }
        }
        assertThat(received()).hasSize(8);
    }

    @Test
    void accessDependsOnThePermissionAndTheUnit() throws Exception {
        book(DAY, 14);
        String other = createUnit(unique("Outra"));
        String[] stranger = {"notification:read@" + other, "notification:manage@" + other};
        send(get(NOTIFICATIONS), stranger).andExpect(jsonPath("$.totalItems").value(0));
        send(get(NOTIFICATIONS), "appointment:read").andExpect(status().isForbidden());
        send(get(SETTINGS), stranger)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].emailEnabled").value(false))
                .andExpect(jsonPath("$[0].reminderHours").value(24));
        String body = "{'appEnabled': false, 'emailEnabled': false, 'whatsappEnabled': false, "
                + "'reminderHours': 2, 'packageDays': 3, 'disabledTypes': []}";
        send(put(SETTINGS + "/" + unit), body, stranger).andExpect(status().isNotFound());
        send(put(SETTINGS + "/" + unit), body.replace("2,", "0,"), ADMIN).andExpect(status().isBadRequest());
    }

    private List<MimeMessage> received() throws Exception {
        List<MimeMessage> mails = new ArrayList<>();
        for (MimeMessage mail : mailServer.getReceivedMessages()) {
            if (mail.getAllRecipients()[0].toString().equals(address)) {
                mails.add(mail);
            }
        }
        return mails;
    }

    private ResultActions configure(boolean email, int hours, int days, String disabled) throws Exception {
        return send(
                put(SETTINGS + "/" + unit),
                """
                {'appEnabled': false, 'emailEnabled': %s, 'whatsappEnabled': false,
                    'reminderHours': %d, 'packageDays': %d, 'disabledTypes': [%s]}""".formatted(email, hours, days, disabled),
                ADMIN);
    }

    private ResultActions list() throws Exception {
        return send(get(NOTIFICATIONS).param("unitId", unit), ADMIN).andExpect(status().isOk());
    }

    private ResultActions list(String type) throws Exception {
        return send(get(NOTIFICATIONS).param("unitId", unit).param("type", type), ADMIN)
                .andExpect(status().isOk());
    }

    private String createClient(String email) throws Exception {
        String phone = "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
        String optional = email == null ? "" : ", 'email': '%s'".formatted(email);
        return create("/api/v1/clients", "{'name': 'Clara', 'phone': '%s'%s}".formatted(phone, optional));
    }

    private String book(LocalDate day, int hour) throws Exception {
        return create(
                APPOINTMENTS,
                """
                {'unitId': '%s', 'clientId': '%s', 'startsAt': '%sT%02d:00',
                    'items': [{'serviceId': '%s', 'professionalId': '%s'}]}"""
                        .formatted(unit, client, day, hour, service, ana));
    }

    private ResultActions reschedule(String appointment, int hour) throws Exception {
        return send(
                patch(APPOINTMENTS + "/" + appointment),
                "{'version': %d, 'startsAt': '%sT%02d:00'}".formatted(version(appointment), DAY, hour),
                ADMIN);
    }

    /** @param change a situação e, no cancelamento, os outros campos */
    private ResultActions changeStatus(String appointment, String change) throws Exception {
        return send(
                put(APPOINTMENTS + "/" + appointment + "/status"),
                "{'version': %d, 'status': %s}".formatted(version(appointment), change),
                ADMIN);
    }

    private int version(String appointment) {
        return jdbc.queryForObject(
                "SELECT version FROM appointment WHERE id = ?::uuid", Integer.class, appointment);
    }

    private void pay(String sale, UUID request, String amount) throws Exception {
        send(
                        post("/api/v1/sales/" + sale + "/payments"),
                        "{'requestId': '%s', 'method': 'PIX', 'amount': %s}".formatted(request, amount),
                        ADMIN)
                .andExpect(status().isCreated());
    }

    private static Instant at(LocalDate day, int hour) {
        return LocalDateTime.of(day, LocalTime.of(hour, 0)).atZone(ZONE).toInstant();
    }

    private String createUnit(String name) throws Exception {
        return create("/api/v1/units", "{'name': '%s', 'timeZone': 'America/Sao_Paulo'}".formatted(name));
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

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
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
