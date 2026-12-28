package com.agendamentoestetica.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.icegreen.greenmail.util.GreenMail;
import com.jayway.jsonpath.JsonPath;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
class ClientAccountApiTests {

    private static final String AUTH = "/api/v1/auth";
    private static final String ACCOUNTS = "/api/v1/client-accounts";
    private static final String PASSWORD = "uma frase comprida";
    private static final Pattern CODE = Pattern.compile("\\b\\d{6}\\b");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private GreenMail mailServer;

    private String actorId;
    private String email;
    private String phone;
    /** Um por teste, para que as tentativas de um não bloqueiem o outro. */
    private String address;

    @BeforeEach
    void prepare() {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        email = "lia-" + UUID.randomUUID() + "@teste.local";
        phone = "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
        address = UUID.randomUUID().toString();
        if (!mailServer.isRunning()) {
            mailServer.start();
        }
    }

    // Cadastro

    @Test
    void aClientSignsUpWithTheCodeAndIsLoggedIn() throws Exception {
        String token = JsonPath.read(body(signUp().andExpect(status().isOk())), "$.accessToken");
        call(get("/api/v1/me"), token)
                .andExpect(jsonPath("$.name").value("Lia Prado"))
                .andExpect(jsonPath("$.access[0].role").value("CLIENT"))
                .andExpect(jsonPath("$.units.length()").value(0));
        call(get("/api/v1/clients"), token).andExpect(status().isForbidden());
        call(get("/api/v1/appointments"), token).andExpect(status().isForbidden());
        staff(get("/api/v1/clients").param("search", email))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].phone").value(phone));
        login(PASSWORD).andExpect(status().isOk());
        // A lista de usuários continua sendo a da equipe.
        staff(get("/api/v1/users").param("search", email)).andExpect(jsonPath("$.totalItems").value(0));
        staff(get("/api/v1/users").param("search", email).param("role", "CLIENT"))
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void theCodeWorksOnceAndOnlyForItsEmailAndPurpose() throws Exception {
        requestCode("/signup").andExpect(status().isNoContent());
        String code = lastCode();
        confirm(code.equals("000000") ? "000001" : "000000")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CODE"));
        send(
                        post(AUTH + "/password-reset-confirmation"),
                        "{'email': '%s', 'code': '%s', 'password': '%s'}".formatted(email, code, PASSWORD))
                .andExpect(jsonPath("$.code").value("INVALID_CODE"));
        String own = email;
        email = "outra-" + UUID.randomUUID() + "@teste.local";
        confirm(code).andExpect(jsonPath("$.code").value("INVALID_CODE"));
        email = own.toUpperCase();
        confirm(code).andExpect(status().isOk());
        email = own;
        confirm(code).andExpect(jsonPath("$.code").value("INVALID_CODE"));
    }

    @Test
    void theRightCodeStopsWorkingAfterFiveWrongOnes() throws Exception {
        requestCode("/signup");
        String code = lastCode();
        for (int attempt = 0; attempt < 5; attempt++) {
            confirm(code.equals("000000") ? "000001" : "000000").andExpect(status().isBadRequest());
        }
        confirm(code).andExpect(jsonPath("$.code").value("INVALID_CODE"));
    }

    @Test
    void theAnswerDoesNotRevealWhoHasAnAccount() throws Exception {
        signUp();
        requestCode("/signup").andExpect(status().isNoContent());
        assertThat(mails().getLast().getSubject()).isEqualTo("Você já tem uma conta");
        assertThat(CODE.matcher(text(mails().getLast())).find()).isFalse();
        email = "ninguem-" + UUID.randomUUID() + "@teste.local";
        requestCode("/password-reset").andExpect(status().isNoContent());
        assertThat(mails().getLast().getSubject()).isEqualTo("Não encontramos a sua conta");
    }

    @Test
    void nobodyIsFloodedWithCodes() throws Exception {
        for (int request = 0; request < 5; request++) {
            requestCode("/signup").andExpect(status().isNoContent());
        }
        requestCode("/signup").andExpect(status().isTooManyRequests());
    }

    @Test
    void theFailureToSendIsReported() throws Exception {
        mailServer.stop();
        requestCode("/signup")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("EMAIL_UNAVAILABLE"));
    }

    // Senha

    @Test
    void aClientRecoversThePasswordAndTheStaffDoesNot() throws Exception {
        String refresh = JsonPath.read(body(signUp()), "$.refreshToken");
        requestCode("/password-reset").andExpect(status().isNoContent());
        send(
                        post(AUTH + "/password-reset-confirmation"),
                        "{'email': '%s', 'code': '%s', 'password': 'outra frase comprida'}"
                                .formatted(email, lastCode()))
                .andExpect(status().isNoContent());
        login(PASSWORD).andExpect(status().isUnauthorized());
        login("outra frase comprida").andExpect(status().isOk());
        send(post(AUTH + "/refresh"), "{'refreshToken': '%s'}".formatted(refresh))
                .andExpect(status().isUnauthorized());

        email = "equipe-" + UUID.randomUUID() + "@teste.local";
        staff(
                        post("/api/v1/users"),
                        "{'name': 'Rita', 'email': '%s', 'roles': [{'role': 'ADMIN'}]}".formatted(email))
                .andExpect(status().isCreated());
        requestCode("/password-reset").andExpect(status().isNoContent());
        assertThat(mails().getLast().getSubject()).isEqualTo("Peça um link para trocar a senha");
    }

    // Ligação com o cadastro da recepção

    @Test
    void whoConfirmsTheEmailOfAClientUsesThatRecord() throws Exception {
        String known =
                createClient("Lia P.", ", 'email': '%s', 'notes': 'Prefere manhã'".formatted(email.toUpperCase()));
        String token = JsonPath.read(body(signUp().andExpect(status().isOk())), "$.accessToken");
        String account = JsonPath.read(body(call(get("/api/v1/me"), token)), "$.id");
        staff(get("/api/v1/clients").param("search", email))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(known))
                .andExpect(jsonPath("$.items[0].name").value("Lia Prado"))
                .andExpect(jsonPath("$.items[0].phone").value(phone));
        staff(get("/api/v1/clients/" + known)).andExpect(jsonPath("$.notes").value("Prefere manhã"));
        staff(get("/api/v1/clients/" + known + "/account"))
                .andExpect(jsonPath("$.accountId").value(account))
                .andExpect(jsonPath("$.records.length()").value(1))
                .andExpect(jsonPath("$.records[0].main").value(true));
        staff(delete(ACCOUNTS + "/" + account + "/links/" + known)).andExpect(status().isConflict());

        // O cadastro era da recepção, então a exclusão da conta não apaga os dados sem a equipe avaliar.
        close(token, PASSWORD).andExpect(status().isNoContent());
        staff(get("/api/v1/clients/" + known))
                .andExpect(jsonPath("$.name").value("Lia Prado"))
                .andExpect(jsonPath("$.deletionRequestedAt").isNotEmpty());
        signUp().andExpect(status().isOk());
        assertThat(clientOf(email)).isEqualTo(known);
        staff(get("/api/v1/clients/" + known)).andExpect(jsonPath("$.deletionRequestedAt").doesNotExist());
    }

    @Test
    void theEmailOfAnotherAccountDoesNotOpenItsRecord() throws Exception {
        String wanted = "bia-" + UUID.randomUUID() + "@teste.local";
        String owner = email;
        signUp().andExpect(status().isOk());
        String record = clientOf(owner);
        staff(patch("/api/v1/clients/" + record), "{'version': 0, 'email': '%s'}".formatted(wanted))
                .andExpect(status().isOk());
        email = wanted;
        String token = JsonPath.read(body(signUp().andExpect(status().isOk())), "$.accessToken");
        String account = JsonPath.read(body(call(get("/api/v1/me"), token)), "$.id");
        staff(get("/api/v1/clients/" + record + "/account"))
                .andExpect(jsonPath("$.accountId").value(not(account)));
    }

    @Test
    void theStaffDecidesWhetherAnAccountWithTheSamePhoneIsOfAnExistingClient() throws Exception {
        String known = createClient("Lia P.", ", 'whatsapp': '+55 %s'".formatted(phone));
        String sister = createClient("Bia P.", ", 'phone': '%s', 'allowDuplicatePhone': true".formatted(phone));
        String token = JsonPath.read(body(signUp()), "$.accessToken");
        String account = JsonPath.read(body(call(get("/api/v1/me"), token)), "$.id");
        String original = clientOf(email);
        assertThat(matchesOf(account)).containsExactlyInAnyOrder(known, sister);

        staff(post(ACCOUNTS + "/" + account + "/rejections"), "{'clientId': '%s'}".formatted(sister))
                .andExpect(status().isNoContent());
        assertThat(matchesOf(account)).containsExactly(known);
        staff(post(ACCOUNTS + "/" + account + "/links"), "{'clientId': '%s'}".formatted(known))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.records.length()").value(2))
                .andExpect(jsonPath("$.records[0].main").value(false))
                .andExpect(jsonPath("$.records[0].removable").value(false))
                .andExpect(jsonPath("$.records[1].main").value(true));
        assertThat(matchesOf(account)).isEmpty();
        staff(post(ACCOUNTS + "/" + account + "/links"), "{'clientId': '%s'}".formatted(sister))
                .andExpect(status().isConflict());
        staff(get("/api/v1/clients/" + known + "/account")).andExpect(jsonPath("$.accountId").value(account));
        // A lista mostra a pessoa uma vez, com os dados que ela informou.
        staff(get("/api/v1/clients").param("search", "Lia Prado").param("size", "100"))
                .andExpect(jsonPath("$.items[?(@.id == '%s')]".formatted(original)).isEmpty())
                .andExpect(jsonPath("$.items[?(@.id == '%s')].email".formatted(known)).value(email));

        staff(delete(ACCOUNTS + "/" + account + "/links/" + original)).andExpect(status().isConflict());
        staff(delete(ACCOUNTS + "/" + account + "/links/" + known))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.records.length()").value(1))
                .andExpect(jsonPath("$.records[0].main").value(true));
        assertThat(clientOf(email)).isEqualTo(original);
        staff(get("/api/v1/clients/" + known + "/account")).andExpect(jsonPath("$.accountId").doesNotExist());
        call(get(ACCOUNTS + "/matches"), token).andExpect(status().isForbidden());
        call(post(ACCOUNTS + "/" + account + "/links"), token, "{'clientId': '%s'}".formatted(known))
                .andExpect(status().isForbidden());
    }

    // Consentimentos

    @Test
    void theClientAnswersTheTermsAlone() throws Exception {
        String term = JsonPath.read(
                body(staff(post("/api/v1/consent-terms"), "{'type': 'IMAGE_USE', 'body': 'Uso de imagem'}")
                        .andExpect(status().isCreated())),
                "$.id");
        String token = JsonPath.read(body(signUp()), "$.accessToken");
        String mine = "$[?(@.term.id == '%s')]".formatted(term);
        call(get("/api/v1/me/consents"), token).andExpect(jsonPath(mine + ".outdated").value(false));
        String consent = JsonPath.read(
                body(call(post("/api/v1/me/consents"), token, "{'termId': '%s'}".formatted(term))
                        .andExpect(status().isCreated())),
                "$.id");
        call(get("/api/v1/me/consents"), token).andExpect(jsonPath(mine + ".consentId").value(consent));
        staff(get("/api/v1/clients/" + clientOf(email) + "/consents"))
                .andExpect(jsonPath("$[0].id").value(consent));
        String owner = token;
        email = "outra-" + UUID.randomUUID() + "@teste.local";
        String stranger = JsonPath.read(body(signUp()), "$.accessToken");
        call(post("/api/v1/me/consents/" + consent + "/revocation"), stranger).andExpect(status().isNotFound());
        call(post("/api/v1/me/consents/" + consent + "/revocation"), owner).andExpect(status().isOk());
        staff(get("/api/v1/me/consents")).andExpect(status().isForbidden());
    }

    // Exclusão

    @Test
    void closingAnUnusedAccountErasesThePersonalData() throws Exception {
        String token = JsonPath.read(body(signUp()), "$.accessToken");
        String client = clientOf(email);
        close(token, "senha errada mesmo").andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        close(token, PASSWORD).andExpect(status().isNoContent());
        call(get("/api/v1/me"), token).andExpect(status().isUnauthorized());
        login(PASSWORD).andExpect(status().isUnauthorized());
        staff(get("/api/v1/clients/" + client))
                .andExpect(jsonPath("$.name").value("Cadastro excluído"))
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM app_user WHERE email = ?::citext OR phone = ?",
                        Integer.class,
                        email,
                        phone))
                .isZero();
        // O e-mail fica livre para a pessoa voltar um dia.
        signUp().andExpect(status().isOk());
    }

    @Test
    void closingAUsedAccountKeepsTheHistoryAndMarksTheClient() throws Exception {
        String token = JsonPath.read(body(signUp()), "$.accessToken");
        String client = clientOf(email);
        String appointment = book(client);
        close(token, PASSWORD).andExpect(status().isConflict());
        staff(
                        put("/api/v1/appointments/" + appointment + "/status"),
                        "{'version': 0, 'status': 'CANCELLED', 'cancelledBy': 'CLIENT', 'reason': 'Viagem'}")
                .andExpect(status().isOk());
        close(token, PASSWORD).andExpect(status().isNoContent());
        staff(get("/api/v1/clients/" + client))
                .andExpect(jsonPath("$.name").value("Lia Prado"))
                .andExpect(jsonPath("$.deletionRequestedAt").isNotEmpty());
    }

    @Test
    void theStaffCannotCloseTheirOwnAccount() throws Exception {
        String token = JsonPath.read(
                body(send(
                        post(AUTH + "/login"),
                        "{'email': '%s', 'password': '%s', 'client': 'MOBILE'}"
                                .formatted(IntegrationTest.ADMIN_EMAIL, IntegrationTest.ADMIN_PASSWORD))),
                "$.accessToken");
        close(token, IntegrationTest.ADMIN_PASSWORD).andExpect(status().isForbidden());
    }

    private String book(String client) throws Exception {
        String unique = UUID.randomUUID().toString();
        String unit = created("/api/v1/units", "{'name': '%s', 'timeZone': 'America/Sao_Paulo'}".formatted(unique));
        String category = created("/api/v1/service-categories", "{'name': '%s'}".formatted(unique));
        String service = created(
                "/api/v1/services",
                "{'name': '%s', 'categoryId': '%s', 'durationMinutes': 30, 'price': 80}".formatted(unique, category));
        String professional = created(
                "/api/v1/professionals",
                "{'name': 'Ana', 'bond': 'EMPLOYEE', 'unitIds': ['%s'], 'serviceIds': ['%s']}"
                        .formatted(unit, service));
        LocalDate day = LocalDate.now().plusDays(3);
        staff(put("/api/v1/professionals/" + professional + "/schedule"), """
                {'version': 0, 'unitId': '%s',
                    'periods': [{'day': '%s', 'startsAt': '08:00', 'endsAt': '20:00'}]}"""
                        .formatted(unit, day.getDayOfWeek())).andExpect(status().isOk());
        return created("/api/v1/appointments", """
                {'unitId': '%s', 'clientId': '%s', 'startsAt': '%sT10:00',
                    'items': [{'serviceId': '%s', 'professionalId': '%s'}]}"""
                        .formatted(unit, client, day, service, professional));
    }

    private List<String> matchesOf(String account) throws Exception {
        return JsonPath.read(
                body(staff(get(ACCOUNTS + "/matches")).andExpect(status().isOk())),
                "$[?(@.accountId == '%s')].client.id".formatted(account));
    }

    private String clientOf(String email) throws Exception {
        return JsonPath.read(body(staff(get("/api/v1/clients").param("search", email))), "$.items[0].id");
    }

    private String createClient(String name, String more) throws Exception {
        return created("/api/v1/clients", "{'name': '%s'%s}".formatted(name, more));
    }

    private String created(String path, String json) throws Exception {
        return JsonPath.read(body(staff(post(path), json).andExpect(status().isCreated())), "$.id");
    }

    private ResultActions signUp() throws Exception {
        requestCode("/signup").andExpect(status().isNoContent());
        return confirm(lastCode());
    }

    private ResultActions requestCode(String path) throws Exception {
        return send(post(AUTH + path), "{'email': '%s'}".formatted(email));
    }

    private ResultActions confirm(String code) throws Exception {
        return send(post(AUTH + "/signup-confirmation"), """
                {'email': '%s', 'code': '%s', 'name': 'Lia Prado', 'phone': '%s', 'password': '%s',
                    'client': 'MOBILE'}""".formatted(email, code, phone, PASSWORD));
    }

    private ResultActions login(String password) throws Exception {
        return send(
                post(AUTH + "/login"),
                "{'email': '%s', 'password': '%s', 'client': 'MOBILE'}".formatted(email, password));
    }

    private ResultActions close(String token, String password) throws Exception {
        return call(post("/api/v1/me/closure"), token, "{'password': '%s'}".formatted(password));
    }

    private String lastCode() throws Exception {
        Matcher code = CODE.matcher(text(mails().getLast()));
        assertThat(code.find()).isTrue();
        return code.group();
    }

    private static String text(MimeMessage mail) throws Exception {
        return mail.getContent().toString();
    }

    private List<MimeMessage> mails() throws Exception {
        List<MimeMessage> mails = new ArrayList<>();
        for (MimeMessage mail : mailServer.getReceivedMessages()) {
            if (mail.getAllRecipients()[0].toString().equalsIgnoreCase(email)) {
                mails.add(mail);
            }
        }
        return mails;
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(content(request, json).with(call -> {
            call.setRemoteAddr(address);
            return call;
        }));
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token, String json) throws Exception {
        return call(content(request, json), token);
    }

    private ResultActions staff(MockHttpServletRequestBuilder request, String json) throws Exception {
        return staff(content(request, json));
    }

    private ResultActions staff(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(user(actorId)
                .authorities(Arrays.stream(new String[] {
                            "ROLE_ADMIN", "client:read", "client:manage", "consent-term:manage",
                            "user:read", "user:manage", "unit:manage",
                            "catalog:manage", "professional:manage", "appointment:read", "appointment:manage"
                        })
                        .map(SimpleGrantedAuthority::new)
                        .toList())));
    }

    private static MockHttpServletRequestBuilder content(MockHttpServletRequestBuilder request, String json) {
        return request.contentType(MediaType.APPLICATION_JSON).content(json.replace('\'', '"'));
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
