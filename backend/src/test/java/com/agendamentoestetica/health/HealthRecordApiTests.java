package com.agendamentoestetica.health;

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
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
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
class HealthRecordApiTests {

    private static final String[] ADMIN = {
        "ROLE_ADMIN",
        "health-record:manage",
        "client:read",
        "client:manage",
        "consent-term:manage",
        "professional:read",
        "professional:manage",
        "catalog:read",
        "catalog:manage",
        "appointment:read",
        "appointment:manage",
        "unit:manage",
        "user:read",
        "user:manage",
        "audit:read"
    };

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String actorId;
    private String client;
    private String consent;

    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        long number = System.nanoTime() % 100_000_000L;
        client = create("/api/v1/clients", "{'name': 'Clara', 'phone': '119%08d'}".formatted(number));
        String term = create("/api/v1/consent-terms", "{'type': 'HEALTH_DATA', 'body': 'Autorizo.'}");
        consent = create("/api/v1/clients/" + client + "/consents", "{'termId': '%s'}".formatted(term));
    }

    @Test
    void keepsEveryVersionAndLogsEveryReadWithoutTheContent() throws Exception {
        send(get(path()), ADMIN)
                .andExpect(jsonPath("$.consented").value(true))
                .andExpect(jsonPath("$.versions.length()").value(0));
        assertThat(actions()).noneMatch(action -> action.startsWith("client.health"));

        save(0, "Látex").andExpect(status().isOk());
        save(0, "Outra").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("STALE_VERSION"));
        save(1, "Látex e dipirona")
                .andExpect(jsonPath("$.versions.length()").value(2))
                .andExpect(jsonPath("$.versions[0].allergies").value("Látex e dipirona"))
                .andExpect(jsonPath("$.versions[0].pregnancy").value("PREGNANT"))
                .andExpect(jsonPath("$.versions[0].careNotes").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.versions[1].allergies").value("Látex"));
        send(get(path()), ADMIN).andExpect(status().isOk());

        assertThat(actions()).containsOnlyOnce("client.health_viewed").filteredOn("client.health_saved"::equals).hasSize(2);
        String log = send(get("/api/v1/audit-logs").param("entityId", client), ADMIN)
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(log).doesNotContain("dipirona", "PREGNANT", "allergies");
        assertThatThrownBy(() -> jdbc.update("UPDATE health_record SET allergies = 'x' WHERE client_id = ?::uuid", client))
                .hasMessageContaining("não aceita alterações");
    }

    @Test
    void withoutConsentNothingIsShownOrSavedButItCanBeErased() throws Exception {
        save(0, "Látex").andExpect(status().isOk());
        send(post("/api/v1/clients/" + client + "/consents/" + consent + "/revocation"), ADMIN)
                .andExpect(status().isOk());

        send(get(path()), ADMIN)
                .andExpect(jsonPath("$.consented").value(false))
                .andExpect(jsonPath("$.versions.length()").value(0))
                .andExpect(jsonPath("$.erasable").value(true));
        save(1, "Outra").andExpect(status().isConflict());
        assertThat(actions()).doesNotContain("client.health_viewed");

        send(delete(path()), ADMIN).andExpect(status().isNoContent());
        send(delete(path()), ADMIN).andExpect(status().isNotFound());
        assertThat(actions()).contains("client.health_erased");
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM health_record WHERE client_id = ?::uuid", Long.class, client))
                .isZero();
    }

    @Test
    void professionalOpensOnlyTheRecordsOfTheirClients() throws Exception {
        save(0, "Látex").andExpect(status().isOk());
        String unit = create(
                "/api/v1/units", "{'name': '%s', 'timeZone': 'America/Sao_Paulo'}".formatted(unique("Unidade")));
        String userId = create(
                "/api/v1/users",
                "{'name': 'Gabi', 'email': '%s@teste.local', 'roles': [{'role': 'PROFESSIONAL', 'unitId': '%s'}]}"
                        .formatted(UUID.randomUUID(), unit));
        String category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        String service = create(
                "/api/v1/services",
                "{'name': '%s', 'categoryId': '%s', 'durationMinutes': 30, 'price': 80}"
                        .formatted(unique("Massagem"), category));
        String gabi = create(
                "/api/v1/professionals",
                "{'name': 'Gabi', 'bond': 'EMPLOYEE', 'userId': '%s', 'unitIds': ['%s'], 'serviceIds': ['%s']}"
                        .formatted(userId, unit, service));
        LocalDate day = LocalDate.now().plusDays(8);
        sendJson(put("/api/v1/professionals/" + gabi + "/schedule"), """
                {'version': 0, 'unitId': '%s', 'periods': [{'day': '%s', 'startsAt': '09:00', 'endsAt': '12:00'}]}"""
                        .formatted(unit, day.getDayOfWeek()), ADMIN)
                .andExpect(status().isOk());

        String admin = actorId;
        String own = "health-record:own@" + unit;
        actorId = userId;
        send(get(path()), own).andExpect(status().isNotFound());

        actorId = admin;
        String appointment = create("/api/v1/appointments", """
                {'unitId': '%s', 'clientId': '%s', 'startsAt': '%sT09:00',
                 'items': [{'serviceId': '%s', 'professionalId': '%s'}]}""".formatted(unit, client, day, service, gabi));
        actorId = userId;
        send(get(path()), own)
                .andExpect(jsonPath("$.versions.length()").value(1))
                .andExpect(jsonPath("$.erasable").value(false));
        save(1, "Nenhuma", own).andExpect(status().isOk());
        send(delete(path()), own).andExpect(status().isForbidden());
        send(get(path()), "health-record:own@" + UUID.randomUUID()).andExpect(status().isNotFound());

        actorId = admin;
        sendJson(
                        put("/api/v1/appointments/" + appointment + "/status"),
                        "{'version': 0, 'status': 'CANCELLED', 'reason': 'x', 'cancelledBy': 'CLIENT'}",
                        ADMIN)
                .andExpect(status().isOk());
        actorId = userId;
        send(get(path()), own).andExpect(status().isNotFound());
    }

    @Test
    void receptionHasNoAccess() throws Exception {
        String[] reception = {"client:read", "client:manage", "appointment:read", "appointment:manage"};
        send(get(path()), reception).andExpect(status().isForbidden());
        save(0, "x", reception).andExpect(status().isForbidden());
        send(delete(path()), reception).andExpect(status().isForbidden());
    }

    private String path() {
        return "/api/v1/clients/" + client + "/health-record";
    }

    private ResultActions save(int version, String allergies) throws Exception {
        return save(version, allergies, ADMIN);
    }

    private ResultActions save(int version, String allergies, String... authorities) throws Exception {
        return sendJson(
                put(path()),
                "{'version': %d, 'allergies': ' %s ', 'pregnancy': 'PREGNANT', 'careNotes': ' '}"
                        .formatted(version, allergies),
                authorities);
    }

    private List<String> actions() {
        return jdbc.queryForList("SELECT action FROM audit_log WHERE entity_id = ?::uuid", String.class, client);
    }

    private static String unique(String prefix) {
        return prefix + " " + UUID.randomUUID();
    }

    private String create(String path, String json) throws Exception {
        return create(path, json, ADMIN);
    }

    private String create(String path, String json, String[] authorities) throws Exception {
        String response = sendJson(post(path), json, authorities)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String... authorities) throws Exception {
        return mvc.perform(request.with(user(actorId)
                .authorities(Arrays.stream(authorities)
                        .map(SimpleGrantedAuthority::new)
                        .toList())));
    }

    /** Aspas simples deixam o JSON legível dentro do Java. */
    private ResultActions sendJson(MockHttpServletRequestBuilder request, String json, String... authorities)
            throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(json.replace('\'', '"')), authorities);
    }
}
