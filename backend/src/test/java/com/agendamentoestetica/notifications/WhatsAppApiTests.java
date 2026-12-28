package com.agendamentoestetica.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.agendamentoestetica.WhatsAppStub;
import com.agendamentoestetica.notifications.service.DeliveryDispatcher;
import com.icegreen.greenmail.util.GreenMail;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;

@IntegrationTest
class WhatsAppApiTests {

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
    private static final String TEXTS = "/api/v1/whatsapp-texts";
    private static final String WEBHOOK = "/api/v1/webhooks/whatsapp";
    private static final LocalDate DAY =
            LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(3);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DeliveryDispatcher dispatcher;

    @Autowired
    private WhatsAppStub whatsApp;

    @Autowired
    private GreenMail mailServer;

    private String actorId;
    private String unit;
    private String unitName;
    private String service;
    private String ana;
    private String client;
    private String address;
    private String phone;
    private String number;

    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unitName = unique("Unidade");
        unit = create("/api/v1/units", "{'name': '%s', 'timeZone': 'America/Sao_Paulo'}".formatted(unitName));
        String category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        service = create(
                "/api/v1/services",
                "{'name': '%s', 'categoryId': '%s', 'durationMinutes': 60, 'price': 150}"
                        .formatted(unique("Peeling"), category));
        ana = create(
                "/api/v1/professionals",
                "{'name': 'Ana', 'bond': 'EMPLOYEE', 'unitIds': ['%s'], 'serviceIds': ['%s']}"
                        .formatted(unit, service));
        send(
                        put("/api/v1/professionals/" + ana + "/schedule"),
                        """
                        {'version': 0, 'unitId': '%s',
                            'periods': [{'day': '%s', 'startsAt': '00:00', 'endsAt': '23:59'}]}"""
                                .formatted(unit, DAY.getDayOfWeek()),
                        ADMIN)
                .andExpect(status().isOk());
        phone = "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
        number = "55" + phone;
        address = "clara-" + UUID.randomUUID() + "@teste.local";
        client = createClient(true);
        if (!mailServer.isRunning()) {
            mailServer.start();
        }
        configure(true, true).andExpect(status().isOk());
    }

    @Test
    void theNoticeGoesByWhatsAppAndNotAlsoByEmail() throws Exception {
        book(14);
        dispatcher.dispatch(100);
        dispatcher.dispatch(100);
        List<JsonNode> messages = whatsApp.messagesTo(number);
        assertThat(messages).hasSize(1);
        JsonNode template = messages.getFirst().path("template");
        assertThat(template.path("name").asString()).isEqualTo("horario_marcado_1");
        assertThat(template.at("/language/code").asString()).isEqualTo("pt_BR");
        JsonNode values = template.at("/components/0/parameters");
        assertThat(values.at("/0/text").asString()).isEqualTo("Clara");
        assertThat(values.at("/1/text").asString()).isEqualTo(unitName);
        assertThat(values.at("/2/text").asString()).endsWith("às 14:00");
        assertThat(mails()).isZero();
        delivery("WHATSAPP", "status", "SENT");
        delivery("EMAIL", "skipReason", "OTHER_CHANNEL");
        send(get("/api/v1/notifications").param("unitId", unit).param("status", "SKIPPED"), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void whoDidNotAcceptIsToldByEmail() throws Exception {
        address = "bia-" + UUID.randomUUID() + "@teste.local";
        client = createClient(false);
        book(14);
        dispatcher.dispatch(100);
        assertThat(whatsApp.messagesTo(number)).isEmpty();
        assertThat(mails()).isEqualTo(1);
        delivery("WHATSAPP", "skipReason", "NO_ADDRESS");
    }

    @Test
    void theEmailTakesOverWhenWhatsAppRefuses() throws Exception {
        whatsApp.failFor(number, 131026);
        book(14);
        dispatcher.dispatch(100);
        dispatcher.dispatch(100);
        assertThat(mails()).isEqualTo(1);
        delivery("WHATSAPP", "status", "FAILED");
        delivery("WHATSAPP", "attempts[0].result", "ADDRESS_REJECTED");
        // O cliente já recebeu, então não há o que reenviar.
        delivery("WHATSAPP", "retryable", false);
    }

    @Test
    void aBusyServiceIsTriedAgain() throws Exception {
        whatsApp.failFor(number, 130429);
        book(14);
        dispatcher.dispatch(100);
        delivery("WHATSAPP", "status", "PENDING");
        delivery("EMAIL", "status", "SKIPPED");
        whatsApp.acceptFor(number);
        jdbc.update("UPDATE notification_delivery SET next_try_at = now() WHERE status = 'PENDING'");
        dispatcher.dispatch(100);
        delivery("WHATSAPP", "status", "SENT");
        assertThat(mails()).isZero();
    }

    @Test
    void bothFailuresCanBeRetriedWithoutTwoNotices() throws Exception {
        whatsApp.failFor(number, 131042);
        mailServer.stop();
        book(14);
        dispatcher.dispatch(100);
        for (int attempt = 0; attempt < 5; attempt++) {
            jdbc.update("UPDATE notification_delivery SET next_try_at = now() WHERE status = 'PENDING'");
            dispatcher.dispatch(100);
        }
        delivery("WHATSAPP", "attempts[0].result", "ACCOUNT_REFUSED");
        delivery("EMAIL", "status", "FAILED");
        mailServer.start();
        whatsApp.acceptFor(number);
        String id = JsonPath.read(body(list()), "$.items[0].id");
        send(post("/api/v1/notifications/" + id + "/retry"), ADMIN).andExpect(status().isOk());
        dispatcher.dispatch(100);
        assertThat(whatsApp.messagesTo(number)).hasSize(1);
        assertThat(mails()).isZero();
    }

    @Test
    void theDeliveryIsConfirmedOnceTheClientReceives() throws Exception {
        book(14);
        dispatcher.dispatch(100);
        String event = statusEvent("delivered", "");
        webhook(event).andExpect(status().isOk());
        webhook(event).andExpect(status().isOk());
        list().andExpect(jsonPath(path("WHATSAPP", "deliveredAt")).isNotEmpty());
        // Uma falha que chega depois é de uma repetição atrasada.
        webhook(statusEvent("failed", ",'errors':[{'code':131026}]")).andExpect(status().isOk());
        delivery("WHATSAPP", "status", "SENT");
    }

    @Test
    void aLateFailurePassesTheNoticeToTheEmail() throws Exception {
        book(14);
        dispatcher.dispatch(100);
        String event = statusEvent("failed", ",'errors':[{'code':131026}]");
        webhook(event).andExpect(status().isOk());
        webhook(event).andExpect(status().isOk());
        delivery("WHATSAPP", "attempts.length()", 2);
        dispatcher.dispatch(100);
        assertThat(mails()).isEqualTo(1);
    }

    @Test
    void anOutdatedNoticeDoesNotComeBackByEmail() throws Exception {
        String visit = book(14);
        dispatcher.dispatch(100);
        String event = statusEvent("failed", ",'errors':[{'code':131026}]");
        send(
                        put("/api/v1/appointments/" + visit + "/status"),
                        "{'version': 0, 'status': 'CANCELLED', 'cancelledBy': 'CLIENT', 'reason': 'Viagem'}",
                        ADMIN)
                .andExpect(status().isOk());
        webhook(event).andExpect(status().isOk());
        dispatcher.dispatch(100);
        assertThat(mails()).isZero();
        assertThat(whatsApp.messagesTo(number)).hasSize(2);
    }

    @Test
    void anEventBeforeTheSendIsRecordedIsAskedAgain() throws Exception {
        book(14);
        dispatcher.dispatch(100);
        String event = statusEvent("delivered", "");
        jdbc.update("""
                UPDATE notification_delivery SET status = 'SENDING', finished_at = NULL, claimed_at = now()
                WHERE status = 'SENT'
                    AND notification_id IN (SELECT id FROM notification WHERE unit_id = ?::uuid)""", unit);
        webhook(event).andExpect(status().isConflict());
        jdbc.update("UPDATE notification_delivery SET claimed_at = now() - interval '1 hour' WHERE status = 'SENDING'");
        dispatcher.dispatch(100);
        delivery("WHATSAPP", "status", "FAILED");
        assertThat(mails()).isZero();
        webhook(event).andExpect(status().isOk());
        delivery("WHATSAPP", "status", "SENT");
    }

    @Test
    void whoAnswersSairStopsReceiving() throws Exception {
        // Muitos celulares ainda aparecem para o WhatsApp sem o nono dígito.
        String old = "55" + phone.substring(0, 2) + phone.substring(3);
        webhook(replyEvent(old, "Quero sair mais cedo")).andExpect(status().isOk());
        accepts(true);
        webhook(replyEvent(phone.charAt(3) >= '6' ? old : number, "Sair.")).andExpect(status().isOk());
        accepts(false);
        book(14);
        dispatcher.dispatch(100);
        assertThat(whatsApp.messagesTo(number)).isEmpty();
        assertThat(mails()).isEqualTo(1);
    }

    @Test
    void onlyMetaIsHeard() throws Exception {
        String event = replyEvent(number, "SAIR");
        mvc.perform(post(WEBHOOK).contentType(MediaType.APPLICATION_JSON).content(event))
                .andExpect(status().isForbidden());
        mvc.perform(post(WEBHOOK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event)
                        .header("X-Hub-Signature-256", "sha256=" + "0".repeat(64)))
                .andExpect(status().isForbidden());
        webhook(event.replace(WhatsAppStub.PHONE_NUMBER_ID, "999")).andExpect(status().isOk());
        accepts(true);
        mvc.perform(get(WEBHOOK)
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", WhatsAppStub.VERIFY_TOKEN)
                        .param("hub.challenge", "12345"))
                .andExpect(status().isOk())
                .andExpect(content().string("12345"));
        mvc.perform(get(WEBHOOK).param("hub.verify_token", "outra").param("hub.challenge", "12345"))
                .andExpect(status().isForbidden());
    }

    @Test
    void theTextsAreSubmittedOnceAndFollowed() throws Exception {
        send(get(TEXTS), "notification:manage@" + unit).andExpect(status().isForbidden());
        send(get(TEXTS), ADMIN).andExpect(jsonPath("$.length()").value(10));
        send(post(TEXTS + "/submission"), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("IN_REVIEW"));
        assertThat(whatsApp.isSubscribed()).isTrue();
        JsonNode sent = whatsApp.templates().get("pagamento_pendente_1");
        assertThat(sent.path("category").asString()).isEqualTo("UTILITY");
        assertThat(sent.at("/components/0/text").asString())
                .isEqualTo("Olá, {{1}}. Falta pagar {{2}} da sua conta de {{3}} na unidade {{4}}. "
                        + "Em caso de dúvida ou mudança, fale com a unidade.");
        assertThat(sent.at("/components/0/example/body_text/0").size()).isEqualTo(4);
        assertThat(sent.at("/components/1/text").asString()).hasSizeLessThanOrEqualTo(60);
        send(post(TEXTS + "/submission"), ADMIN).andExpect(status().isConflict());
        whatsApp.review("pedido_recebido_1", "APPROVED");
        send(get(TEXTS), ADMIN).andExpect(jsonPath("$[0].status").value("APPROVED"));
    }

    private String statusEvent(String status, String more) throws Exception {
        String id = jdbc.queryForObject("""
                SELECT d.id::text FROM notification_delivery d JOIN notification n ON n.id = d.notification_id
                WHERE n.unit_id = ?::uuid AND d.channel = 'WHATSAPP' ORDER BY n.created_at LIMIT 1""",
                String.class, unit);
        return event("'statuses': [{'status': '%s', 'biz_opaque_callback_data': '%s'%s}]".formatted(status, id, more));
    }

    private static String replyEvent(String from, String text) {
        return event("'messages': [{'from': '%s', 'type': 'text', 'text': {'body': '%s'}}]".formatted(from, text));
    }

    private static String event(String value) {
        return "{'entry': [{'changes': [{'field': 'messages', 'value': {'metadata': {'phone_number_id': '%s'}, %s}}]}]}"
                .formatted(WhatsAppStub.PHONE_NUMBER_ID, value)
                .replace('\'', '"');
    }

    private ResultActions webhook(String event) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(WhatsAppStub.APP_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(event.getBytes(StandardCharsets.UTF_8)));
        return mvc.perform(post(WEBHOOK)
                .contentType(MediaType.APPLICATION_JSON)
                .content(event)
                .header("X-Hub-Signature-256", "sha256=" + signature));
    }

    private void accepts(boolean expected) throws Exception {
        send(get("/api/v1/clients/" + client), ADMIN).andExpect(jsonPath("$.whatsappNotices").value(expected));
    }

    private void delivery(String channel, String field, Object expected) throws Exception {
        list().andExpect(jsonPath(path(channel, field)).value(expected));
    }

    private String path(String channel, String field) throws Exception {
        List<String> channels = JsonPath.read(body(list()), "$.items[0].deliveries[*].channel");
        return "$.items[0].deliveries[%d].%s".formatted(channels.indexOf(channel), field);
    }

    private ResultActions list() throws Exception {
        return send(get("/api/v1/notifications").param("unitId", unit), ADMIN).andExpect(status().isOk());
    }

    private long mails() throws Exception {
        long found = 0;
        for (var mail : mailServer.getReceivedMessages()) {
            if (mail.getAllRecipients()[0].toString().equals(address)) {
                found++;
            }
        }
        return found;
    }

    private ResultActions configure(boolean email, boolean whatsapp) throws Exception {
        return send(
                put("/api/v1/notification-settings/" + unit),
                """
                {'appEnabled': false, 'emailEnabled': %s, 'whatsappEnabled': %s, 'reminderHours': 24, 'packageDays': 7,
                    'disabledTypes': []}""".formatted(email, whatsapp),
                ADMIN);
    }

    private String createClient(boolean accepts) throws Exception {
        return create("/api/v1/clients", """
                {'name': 'Clara', 'phone': '%s', 'email': '%s', 'whatsappNotices': %s,
                    'allowDuplicatePhone': true}""".formatted(phone, address, accepts));
    }

    private String book(int hour) throws Exception {
        return create("/api/v1/appointments", """
                {'unitId': '%s', 'clientId': '%s', 'startsAt': '%sT%02d:00',
                    'items': [{'serviceId': '%s', 'professionalId': '%s'}]}"""
                        .formatted(unit, client, DAY, hour, service, ana));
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
