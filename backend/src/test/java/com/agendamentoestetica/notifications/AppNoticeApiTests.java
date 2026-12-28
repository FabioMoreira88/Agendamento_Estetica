package com.agendamentoestetica.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.ExpoStub;
import com.agendamentoestetica.IntegrationTest;
import com.agendamentoestetica.notifications.service.DeliveryDispatcher;
import com.agendamentoestetica.push.service.ReceiptService;
import com.icegreen.greenmail.util.GreenMail;
import com.jayway.jsonpath.JsonPath;
import jakarta.mail.internet.MimeMessage;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;

@IntegrationTest
class AppNoticeApiTests {

    private static final String[] ADMIN = {
        "ROLE_ADMIN",
        "appointment:read",
        "appointment:manage",
        "client:read",
        "client:manage",
        "professional:manage",
        "catalog:manage",
        "unit:manage",
        "notification:read",
        "notification:manage"
    };
    private static final String AUTH = "/api/v1/auth";
    private static final String DEVICE = "/api/v1/me/device";
    private static final String PASSWORD = "uma frase comprida";
    private static final Pattern CODE = Pattern.compile("\\b\\d{6}\\b");
    private static final LocalDate DAY =
            LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(3);

    /** Quando já se pode perguntar o que aconteceu com os avisos. */
    private static final Duration LATER = Duration.ofMinutes(16);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DeliveryDispatcher dispatcher;

    @Autowired
    private ReceiptService receipts;

    @Autowired
    private ExpoStub expo;

    @Autowired
    private GreenMail mailServer;

    private String actorId;
    private String unit;
    private String unitName;
    private String serviceName;
    private String service;
    private String ana;
    private String email;
    private String client;
    private String accessToken;
    private String refreshToken;
    private String phone;

    @BeforeEach
    void prepare() throws Exception {
        if (!mailServer.isRunning()) {
            mailServer.start();
        }
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unitName = unique("Unidade");
        serviceName = unique("Peeling");
        unit = create("/api/v1/units", "{'name': '%s', 'timeZone': 'America/Sao_Paulo'}".formatted(unitName));
        String category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        service = create(
                "/api/v1/services",
                "{'name': '%s', 'categoryId': '%s', 'durationMinutes': 60, 'price': 150}"
                        .formatted(serviceName, category));
        ana = create(
                "/api/v1/professionals",
                "{'name': 'Ana', 'bond': 'EMPLOYEE', 'unitIds': ['%s'], 'serviceIds': ['%s']}"
                        .formatted(unit, service));
        staff(put("/api/v1/professionals/" + ana + "/schedule"), """
                {'version': 0, 'unitId': '%s',
                    'periods': [{'day': '%s', 'startsAt': '00:00', 'endsAt': '23:59'}]}"""
                        .formatted(unit, DAY.getDayOfWeek())).andExpect(status().isOk());
        configure(true).andExpect(status().isOk());
        signUp();
        client = JsonPath.read(body(staff(get("/api/v1/clients").param("search", email))), "$.items[0].id");
        phone = device();
    }

    @AfterEach
    void restore() {
        expo.answerWith(200);
    }

    @Test
    void theNoticeGoesToThePhoneAndNotAlsoByEmail() throws Exception {
        register(accessToken, phone).andExpect(status().isNoContent());
        String visit = book(14);
        dispatcher.dispatch(100);
        dispatcher.dispatch(100);
        assertThat(expo.messagesTo(phone)).hasSize(1);
        JsonNode message = expo.messagesTo(phone).getFirst();
        assertThat(message.path("title").asString()).isEqualTo("Horário marcado");
        // O aviso aparece na tela bloqueada, então não pode dizer qual é o procedimento.
        assertThat(message.path("body").asString()).contains(unitName).doesNotContain(serviceName);
        assertThat(message.at("/data/type").asString()).isEqualTo("APPOINTMENT_BOOKED");
        assertThat(message.at("/data/subjectId").asString()).isEqualTo(visit);
        assertThat(message.path("channelId").asString()).isEqualTo("avisos");
        assertThat(message.path("ttl").asLong()).isPositive();
        assertThat(notices()).isZero();
        delivery("APP", "status", "SENT");
        delivery("EMAIL", "skipReason", "OTHER_CHANNEL");
        receipts.check(Instant.now().plus(LATER));
        delivery("APP", "status", "SENT");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM push_ticket WHERE token = ?", Integer.class, phone))
                .isZero();
    }

    @Test
    void whoDidNotActivateIsToldByEmail() throws Exception {
        book(14);
        dispatcher.dispatch(100);
        assertThat(notices()).isEqualTo(1);
        delivery("APP", "skipReason", "NO_ADDRESS");
    }

    @Test
    void aPhoneWithoutTheAppIsForgottenAndTheEmailTakesOver() throws Exception {
        register(accessToken, phone);
        expo.failFor(phone, "DeviceNotRegistered");
        book(14);
        dispatcher.dispatch(100);
        dispatcher.dispatch(100);
        assertThat(notices()).isEqualTo(1);
        delivery("APP", "attempts[0].result", "ADDRESS_REJECTED");
        assertThat(isRegistered(phone)).isFalse();
    }

    @Test
    void aFailureToldLaterPassesTheNoticeToTheEmail() throws Exception {
        register(accessToken, phone);
        expo.failLaterFor(phone, "DeviceNotRegistered");
        book(14);
        dispatcher.dispatch(100);
        delivery("APP", "status", "SENT");
        // Cedo demais para perguntar.
        receipts.check(Instant.now());
        delivery("APP", "status", "SENT");
        receipts.check(Instant.now().plus(LATER));
        receipts.check(Instant.now().plus(LATER));
        delivery("APP", "status", "FAILED");
        delivery("APP", "attempts.length()", 2);
        assertThat(isRegistered(phone)).isFalse();
        dispatcher.dispatch(100);
        assertThat(notices()).isEqualTo(1);
    }

    @Test
    void onePhoneReceivingIsEnough() throws Exception {
        register(accessToken, phone);
        String broken = device();
        String late = device();
        register(login(), broken);
        register(login(), late);
        expo.failFor(broken, "DeviceNotRegistered");
        expo.failLaterFor(late, "InvalidCredentials");
        book(14);
        dispatcher.dispatch(100);
        receipts.check(Instant.now().plus(LATER));
        dispatcher.dispatch(100);
        assertThat(expo.messagesTo(phone)).hasSize(1);
        assertThat(notices()).isZero();
        delivery("APP", "status", "SENT");
        assertThat(isRegistered(phone)).isTrue();
        assertThat(isRegistered(broken)).isFalse();
        assertThat(isRegistered(late)).isTrue();
    }

    @Test
    void aBusyServiceIsTriedAgainAndARefusalIsNot() throws Exception {
        register(accessToken, phone);
        expo.answerWith(503);
        book(14);
        dispatcher.dispatch(100);
        delivery("APP", "status", "PENDING");
        assertThat(notices()).isZero();
        expo.answerWith(200);
        jdbc.update("UPDATE notification_delivery SET next_try_at = now() WHERE status = 'PENDING'");
        dispatcher.dispatch(100);
        delivery("APP", "status", "SENT");

        expo.answerWith(400);
        book(16);
        dispatcher.dispatch(100);
        dispatcher.dispatch(100);
        delivery("APP", "attempts[0].result", "ACCOUNT_REFUSED");
        assertThat(notices()).isEqualTo(1);
    }

    @Test
    void leavingTheAccountStopsTheNoticesOnThatPhone() throws Exception {
        register(accessToken, phone);
        mvc.perform(json(post(AUTH + "/logout"), "{'refreshToken': '%s'}".formatted(refreshToken)))
                .andExpect(status().isNoContent());
        book(14);
        dispatcher.dispatch(100);
        assertThat(expo.messagesTo(phone)).isEmpty();
        assertThat(notices()).isEqualTo(1);
    }

    @Test
    void aSessionThatOnlyExpiredStillReceives() throws Exception {
        register(accessToken, phone);
        jdbc.update("""
                UPDATE user_session SET expires_at = now() - interval '1 day'
                WHERE id = (SELECT session_id FROM push_device WHERE token = ?)""", phone);
        book(14);
        dispatcher.dispatch(100);
        assertThat(expo.messagesTo(phone)).hasSize(1);
    }

    @Test
    void thePhoneBelongsToWhoEnteredLast() throws Exception {
        register(accessToken, phone);
        String first = client;
        signUp();
        register(accessToken, phone).andExpect(status().isNoContent());
        client = first;
        book(14);
        dispatcher.dispatch(100);
        assertThat(expo.messagesTo(phone)).isEmpty();
    }

    @Test
    void thePhoneCanChangeItsAddressOrStop() throws Exception {
        register(accessToken, phone);
        String next = device();
        register(accessToken, next);
        assertThat(isRegistered(phone)).isFalse();
        assertThat(isRegistered(next)).isTrue();
        call(delete(DEVICE), accessToken).andExpect(status().isNoContent());
        assertThat(isRegistered(next)).isFalse();
    }

    @Test
    void closingTheAccountForgetsThePhone() throws Exception {
        register(accessToken, phone);
        call(json(post("/api/v1/me/closure"), "{'password': '%s'}".formatted(PASSWORD)), accessToken)
                .andExpect(status().isNoContent());
        assertThat(isRegistered(phone)).isFalse();
    }

    @Test
    void onlyClientsRegisterRealPhones() throws Exception {
        register(accessToken, "https://exemplo.local").andExpect(status().isBadRequest());
        mvc.perform(json(put(DEVICE), "{'token': '%s'}".formatted(phone))).andExpect(status().isUnauthorized());
        staff(put(DEVICE), "{'token': '%s'}".formatted(phone)).andExpect(status().isForbidden());
    }

    @Test
    void theUnitCanTurnItOff() throws Exception {
        register(accessToken, phone);
        configure(false)
                .andExpect(jsonPath("$.appEnabled").value(false))
                .andExpect(jsonPath("$.appConfigured").value(true));
        book(14);
        dispatcher.dispatch(100);
        assertThat(expo.messagesTo(phone)).isEmpty();
        assertThat(notices()).isEqualTo(1);
    }

    private void signUp() throws Exception {
        email = "lia-" + UUID.randomUUID() + "@teste.local";
        mvc.perform(json(post(AUTH + "/signup"), "{'email': '%s'}".formatted(email)).with(this::fromNewAddress))
                .andExpect(status().isNoContent());
        Matcher code = CODE.matcher(mails().getLast().getContent().toString());
        assertThat(code.find()).isTrue();
        String answer = body(mvc.perform(json(post(AUTH + "/signup-confirmation"), """
                {'email': '%s', 'code': '%s', 'name': 'Lia Prado', 'phone': '119%d', 'password': '%s',
                    'client': 'MOBILE'}""".formatted(
                        email, code.group(), 10_000_000 + (int) (Math.random() * 89_999_999), PASSWORD))
                        .with(this::fromNewAddress))
                .andExpect(status().isOk()));
        accessToken = JsonPath.read(answer, "$.accessToken");
        refreshToken = JsonPath.read(answer, "$.refreshToken");
    }

    private String login() throws Exception {
        return JsonPath.read(
                body(mvc.perform(json(
                                        post(AUTH + "/login"),
                                        "{'email': '%s', 'password': '%s', 'client': 'MOBILE'}"
                                                .formatted(email, PASSWORD))
                                .with(this::fromNewAddress))
                        .andExpect(status().isOk())),
                "$.accessToken");
    }

    /** Para que as tentativas de um teste não bloqueiem o outro. */
    private MockHttpServletRequest fromNewAddress(
            MockHttpServletRequest request) {
        request.setRemoteAddr(UUID.randomUUID().toString());
        return request;
    }

    private static String device() {
        return "ExponentPushToken[%s]".formatted(UUID.randomUUID());
    }

    private ResultActions register(String token, String device) throws Exception {
        return call(json(put(DEVICE), "{'token': '%s'}".formatted(device)), token);
    }

    private boolean isRegistered(String device) {
        return jdbc.queryForObject("SELECT count(*) FROM push_device WHERE token = ?", Integer.class, device) == 1;
    }

    private ResultActions configure(boolean app) throws Exception {
        return staff(put("/api/v1/notification-settings/" + unit), """
                {'appEnabled': %s, 'emailEnabled': true, 'whatsappEnabled': false, 'reminderHours': 24,
                    'packageDays': 7, 'disabledTypes': []}""".formatted(app));
    }

    private String book(int hour) throws Exception {
        return create("/api/v1/appointments", """
                {'unitId': '%s', 'clientId': '%s', 'startsAt': '%sT%02d:00',
                    'items': [{'serviceId': '%s', 'professionalId': '%s'}]}"""
                        .formatted(unit, client, DAY, hour, service, ana));
    }

    private void delivery(String channel, String field, Object expected) throws Exception {
        ResultActions list = staff(get("/api/v1/notifications").param("unitId", unit));
        List<String> channels = JsonPath.read(body(list), "$.items[0].deliveries[*].channel");
        list.andExpect(jsonPath("$.items[0].deliveries[%d].%s".formatted(channels.indexOf(channel), field))
                .value(expected));
    }

    /** Os e-mails do cliente que são avisos, e não códigos de acesso. */
    private long notices() throws Exception {
        long found = 0;
        for (MimeMessage mail : mails()) {
            if (mail.getSubject().startsWith("Horário")) {
                found++;
            }
        }
        return found;
    }

    private List<MimeMessage> mails() throws Exception {
        List<MimeMessage> mails = new ArrayList<>();
        for (MimeMessage mail : mailServer.getReceivedMessages()) {
            if (mail.getAllRecipients()[0].toString().equals(email)) {
                mails.add(mail);
            }
        }
        return mails;
    }

    private static String unique(String prefix) {
        return prefix + " " + UUID.randomUUID();
    }

    private String create(String path, String json) throws Exception {
        return JsonPath.read(body(staff(post(path), json).andExpect(status().isCreated())), "$.id");
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private ResultActions staff(MockHttpServletRequestBuilder request, String json) throws Exception {
        return staff(json(request, json));
    }

    private ResultActions staff(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(user(actorId)
                .authorities(Arrays.stream(ADMIN).map(SimpleGrantedAuthority::new).toList())));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String json) {
        return request.contentType(MediaType.APPLICATION_JSON).content(json.replace('\'', '"'));
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
