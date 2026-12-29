package com.agendamentoestetica.client;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class ClientApiTests {

    private static final String UNIT = "@" + UUID.randomUUID();
    private static final String[] RECEPTION = {"client:read" + UNIT, "client:manage" + UNIT};
    private static final String[] ADMIN = {"client:read", "client:manage", "consent-term:manage", "audit:read"};

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String actorId;

    @BeforeEach
    void findActor() {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
    }

    @Test
    void receptionCreatesAndFindsAClientByNamePhoneAndCpf() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String phone = randomPhone();
        String cpf = randomCpf();
        String id = create("""
                {"name": "  Júlia %s ", "cpf": "%s", "phone": "+55 %s", "birthDate": "1990-05-20",
                 "address": {"city": "São Paulo", "state": "SP"}, "notes": "Prefere manhã"}""".formatted(tag, cpf, phone));

        send(get("/api/v1/clients/" + id), RECEPTION)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Júlia " + tag))
                .andExpect(jsonPath("$.cpf").value(cpf))
                .andExpect(jsonPath("$.phone").value(phone))
                .andExpect(jsonPath("$.birthDate").value("1990-05-20"))
                .andExpect(jsonPath("$.address.city").value("São Paulo"));
        for (String search : new String[] {"julia " + tag, phone, cpf}) {
            send(get("/api/v1/clients").param("search", search), RECEPTION)
                    .andExpect(jsonPath("$.totalItems").value(1))
                    .andExpect(jsonPath("$.items[0].id").value(id))
                    .andExpect(jsonPath("$.items[0].cpf").doesNotHaveJsonPath());
        }
    }

    @Test
    void rejectsInvalidFields() throws Exception {
        send(post("/api/v1/clients"), """
                {"name": "Ana", "cpf": "123.456.789-00", "email": "ana", "birthDate": "2999-01-01"}""", RECEPTION)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.length()").value(3));
    }

    @Test
    void cpfIsUniqueEvenWhenTypedDifferently() throws Exception {
        String cpf = randomCpf();
        create("{\"name\": \"Bia\", \"cpf\": \"%s\"}".formatted(cpf));
        String punctuated = cpf.replaceFirst("(...)(...)(...)(..)", "$1.$2.$3-$4");
        send(post("/api/v1/clients"), "{\"name\": \"Caio\", \"cpf\": \"%s\"}".formatted(punctuated), RECEPTION)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.detail").value("Este CPF já é de Bia."));
    }

    @Test
    void repeatedPhoneIsOnlyAWarning() throws Exception {
        String phone = randomPhone();
        create("{\"name\": \"Mãe\", \"phone\": \"%s\"}".formatted(phone));
        String daughter = "{\"name\": \"Filha\", \"whatsapp\": \"%s\", \"allowDuplicatePhone\": %s}";

        send(post("/api/v1/clients"), daughter.formatted(phone, false), RECEPTION)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_PHONE"))
                .andExpect(jsonPath("$.detail").value("Este telefone já é de Mãe."));
        String id = create(daughter.formatted(phone, true));
        // Editar outro campo não repete o aviso.
        send(patch("/api/v1/clients/" + id), "{\"version\": 0, \"notes\": \"Oi\"}", RECEPTION)
                .andExpect(status().isOk());
    }

    @Test
    void aRepeatedEmailUpdatesTheClientInsteadOfCreatingAnother() throws Exception {
        String email = "eva-" + UUID.randomUUID() + "@teste.local";
        String id = create("""
                {"name": "Eva", "email": "%s", "notes": "Alguma coisa", "whatsappNotices": true}""".formatted(email));
        String phone = randomPhone();
        String again = """
                {"name": "Eva Dias", "email": "%s", "phone": "%s", "address": {}, "updateExisting": %s}""";

        send(post("/api/v1/clients"), again.formatted(email.toUpperCase(), phone, false), RECEPTION)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"))
                .andExpect(jsonPath("$.detail").value("Este e-mail já é de Eva."));
        send(post("/api/v1/clients"), again.formatted(email, phone, true), RECEPTION)
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Eva Dias"))
                .andExpect(jsonPath("$.phone").value(phone))
                .andExpect(jsonPath("$.notes").value("Alguma coisa"))
                .andExpect(jsonPath("$.whatsappNotices").value(true));
        send(get("/api/v1/clients").param("search", email), RECEPTION)
                .andExpect(jsonPath("$.totalItems").value(1));

        String other = create("{\"name\": \"Gil\"}");
        send(patch("/api/v1/clients/" + other), "{\"version\": 0, \"email\": \"%s\"}".formatted(email), RECEPTION)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"3899844189", "389998441890", "11888887777", "988887777", "0011988887777", "1199999 999"})
    void anIncompletePhoneIsRefused(String phone) throws Exception {
        send(post("/api/v1/clients"), "{\"name\": \"Ana\", \"phone\": \"%s\"}".formatted(phone), RECEPTION)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.length()").value(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "38999844189", "(38) 99984-4189", "+55 38 99984-4189", "5538999844189", "(11) 3333-4444", "+351 912 345 678"
    })
    void aCompletePhoneIsAccepted(String phone) throws Exception {
        create("{\"name\": \"Ana\", \"phone\": \"%s\", \"allowDuplicatePhone\": true}".formatted(phone));
    }

    @Test
    void updateChangesOnlyTheGivenFieldsAndAuditOmitsPersonalValues() throws Exception {
        String id = create("""
                {"name": "Davi", "email": "davi@teste.local", "birthDate": "1980-01-31", "notes": "Alguma coisa"}""");

        send(patch("/api/v1/clients/" + id), """
                {"version": 0, "email": "", "birthDate": "", "active": false}""", RECEPTION)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Davi"))
                .andExpect(jsonPath("$.notes").value("Alguma coisa"))
                .andExpect(jsonPath("$.email").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.birthDate").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.active").value(false));
        send(patch("/api/v1/clients/" + id), "{\"version\": 0, \"name\": \"Outro\"}", RECEPTION)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"));
        send(patch("/api/v1/clients/" + id), "{\"version\": 1, \"birthDate\": \"2001-02-30\"}", RECEPTION)
                .andExpect(status().isBadRequest());

        send(get("/api/v1/audit-logs").param("entityId", id), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].entityName").value("Davi"))
                .andExpect(jsonPath("$.items[0].changes.length()").value(3))
                .andExpect(jsonPath("$.items[0].changes.email.before").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.items[0].changes.active.after").value(false))
                .andExpect(jsonPath("$.items[1].changes.length()").value(0));
    }

    @Test
    void consentFollowsTheCurrentTermAndKeepsItsHistory() throws Exception {
        String id = create("{\"name\": \"Elis\"}");
        String first = publishTerm("Primeiro texto");
        String consent = grant(id, first);
        grantRequest(id, first).andExpect(status().isConflict());

        String second = publishTerm("Segundo texto");
        grantRequest(id, first).andExpect(status().isConflict());
        String renewed = grant(id, second);

        String path = "/api/v1/clients/" + id + "/consents";
        send(get(path), RECEPTION)
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(renewed))
                .andExpect(jsonPath("$[0].revokedAt").doesNotHaveJsonPath())
                .andExpect(jsonPath("$[1].id").value(consent))
                .andExpect(jsonPath("$[1].revokedAt").exists());

        send(post(path + "/" + renewed + "/revocation"), RECEPTION)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revokedAt").exists());
        send(post(path + "/" + renewed + "/revocation"), RECEPTION).andExpect(status().isConflict());
        String someoneElse = create("{\"name\": \"Fred\"}");
        send(post("/api/v1/clients/" + someoneElse + "/consents/" + renewed + "/revocation"), RECEPTION)
                .andExpect(status().isNotFound());
    }

    @Test
    void everyOperationRequiresPermission() throws Exception {
        String path = "/api/v1/clients/" + UUID.randomUUID();
        String term = "{\"termId\": \"%s\"}".formatted(UUID.randomUUID());
        String[] other = {"user:read"};
        send(get("/api/v1/clients"), other).andExpect(status().isForbidden());
        send(get(path), other).andExpect(status().isForbidden());
        send(get(path + "/consents"), other).andExpect(status().isForbidden());
        String[] reader = {"client:read"};
        send(post("/api/v1/clients"), "{\"name\": \"X\"}", reader).andExpect(status().isForbidden());
        send(patch(path), "{\"version\": 0}", reader).andExpect(status().isForbidden());
        send(post(path + "/consents"), term, reader).andExpect(status().isForbidden());
        send(post(path + "/consents/" + UUID.randomUUID() + "/revocation"), reader).andExpect(status().isForbidden());
        send(post("/api/v1/consent-terms"), "{\"type\": \"IMAGE_USE\", \"body\": \"X\"}", RECEPTION)
                .andExpect(status().isForbidden());
    }

    private String create(String json) throws Exception {
        return idOf(send(post("/api/v1/clients"), json, RECEPTION).andExpect(status().isCreated()));
    }

    private String publishTerm(String body) throws Exception {
        String json = "{\"type\": \"MARKETING\", \"body\": \"%s\"}".formatted(body);
        return idOf(send(post("/api/v1/consent-terms"), json, ADMIN).andExpect(status().isCreated()));
    }

    private String grant(String clientId, String termId) throws Exception {
        return idOf(grantRequest(clientId, termId).andExpect(status().isCreated()));
    }

    private ResultActions grantRequest(String clientId, String termId) throws Exception {
        return send(
                post("/api/v1/clients/" + clientId + "/consents"),
                "{\"termId\": \"%s\"}".formatted(termId),
                RECEPTION);
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String[] authorities) throws Exception {
        return mvc.perform(request.with(user(actorId)
                .authorities(Arrays.stream(authorities)
                        .map(SimpleGrantedAuthority::new)
                        .toList())));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json, String[] authorities)
            throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(json), authorities);
    }

    private static String randomPhone() {
        return "119" + ThreadLocalRandom.current().nextInt(10_000_000, 100_000_000);
    }

    private static String randomCpf() {
        String digits = String.valueOf(ThreadLocalRandom.current().nextInt(100_000_000, 1_000_000_000));
        for (int length = 9; length < 11; length++) {
            int sum = 0;
            for (int i = 0; i < length; i++) {
                sum += (digits.charAt(i) - '0') * (length + 1 - i);
            }
            digits += sum * 10 % 11 % 10;
        }
        return digits;
    }
}
