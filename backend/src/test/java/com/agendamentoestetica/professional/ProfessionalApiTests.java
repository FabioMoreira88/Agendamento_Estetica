package com.agendamentoestetica.professional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class ProfessionalApiTests {

    private static final String[] ADMIN = {
        "ROLE_ADMIN",
        "professional:read",
        "professional:manage",
        "schedule-block:manage",
        "catalog:read",
        "catalog:manage",
        "unit:manage",
        "user:read",
        "user:manage",
        "audit:read"
    };
    private static final String PROFESSIONALS = "/api/v1/professionals";
    private static final String BLOCKS = "/api/v1/schedule-blocks";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String actorId;
    private String unitA;
    private String unitB;
    private String serviceId;

    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unitA = createUnit("America/Sao_Paulo");
        unitB = createUnit("America/Manaus");
        String categoryId = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        serviceId = create(
                "/api/v1/services",
                "{'name': '%s', 'categoryId': '%s', 'durationMinutes': 60, 'price': 100}"
                        .formatted(unique("Massagem"), categoryId));
    }

    @Test
    void createsAndUpdatesOnlyTheGivenFields() throws Exception {
        String userId = createStaffUser(unitA);
        String id = create(PROFESSIONALS, """
                {'name': ' Ana Lima ', 'phone': '(11) 98888-7777', 'email': 'ana@teste.local', 'specialties': 'Facial',
                 'bond': 'PARTNER', 'userId': '%s', 'unitIds': ['%s'], 'serviceIds': ['%s']}"""
                .formatted(userId, unitA, serviceId));
        send(get(PROFESSIONALS + "/" + id), ADMIN)
                .andExpect(jsonPath("$.name").value("Ana Lima"))
                .andExpect(jsonPath("$.user.id").value(userId))
                .andExpect(jsonPath("$.units[0].id").value(unitA))
                .andExpect(jsonPath("$.services[0].id").value(serviceId))
                .andExpect(jsonPath("$.editable").value(true));

        sendJson(patch(PROFESSIONALS + "/" + id), "{'version': 0, 'phone': '', 'account': {}}", ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.user").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.email").value("ana@teste.local"))
                .andExpect(jsonPath("$.services.length()").value(1))
                .andExpect(jsonPath("$.version").value(1));
        sendJson(patch(PROFESSIONALS + "/" + id), "{'version': 0, 'name': 'X'}", ADMIN)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"));

        send(get("/api/v1/audit-logs").param("entityId", id), ADMIN)
                .andExpect(jsonPath("$.items[0].entityName").value("Ana Lima"))
                .andExpect(jsonPath("$.items[0].changes.length()").value(2))
                // De dados pessoais, só o nome do campo.
                .andExpect(jsonPath("$.items[0].changes.phone.before").doesNotHaveJsonPath());
    }

    @Test
    void anAccountBelongsToOneProfessional() throws Exception {
        String userId = createStaffUser(unitA);
        String json = "{'name': 'Bia', 'bond': 'EMPLOYEE', 'userId': '%s', 'unitIds': ['%s']}".formatted(userId, unitA);
        create(PROFESSIONALS, json);
        sendJson(post(PROFESSIONALS), json, ADMIN).andExpect(status().isConflict());
        sendJson(post(PROFESSIONALS), json.replace(userId, UUID.randomUUID().toString()), ADMIN)
                .andExpect(status().isBadRequest());

        // Um gerente não liga um usuário que ele não pode ver.
        String stranger = createStaffUser(unitB);
        sendJson(post(PROFESSIONALS), json.replace(userId, stranger), managerOf(unitA))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchesByNameUnitAndService() throws Exception {
        String name = unique("Érica");
        String id = create(
                PROFESSIONALS,
                "{'name': '%s', 'bond': 'EMPLOYEE', 'unitIds': ['%s'], 'serviceIds': ['%s']}".formatted(name, unitA, serviceId));
        create(PROFESSIONALS, "{'name': 'Outra', 'bond': 'EMPLOYEE', 'unitIds': ['%s']}".formatted(unitA));
        send(get(PROFESSIONALS).param("search", name.replace("É", "e")), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1));
        send(get(PROFESSIONALS).param("unitId", unitA), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(2));
        send(get(PROFESSIONALS).param("serviceId", serviceId), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(id));
    }

    @Test
    void scheduleKeepsOtherUnitsAndRefusesOverlaps() throws Exception {
        String id = createProfessional(unitA, unitB);
        String schedule = PROFESSIONALS + "/" + id + "/schedule";
        sendJson(
                        put(schedule),
                        schedule(0, unitA, "MONDAY 13:00 18:00", "MONDAY 09:00 12:00", "TUESDAY 09:00 12:00"),
                        ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.schedule.length()").value(3))
                .andExpect(jsonPath("$.schedule[0].startsAt").value("09:00"))
                .andExpect(jsonPath("$.schedule[1].endsAt").value("18:00"));

        sendJson(put(schedule), schedule(1, unitB, "MONDAY 11:30 12:30"), ADMIN)
                .andExpect(status().isConflict());
        sendJson(put(schedule), schedule(1, unitB, "MONDAY 08:00 10:00", "MONDAY 09:00 11:00"), ADMIN)
                .andExpect(status().isBadRequest());
        sendJson(put(schedule), schedule(1, unitB, "FRIDAY 10:00 10:00"), ADMIN)
                .andExpect(status().isBadRequest());
        sendJson(put(schedule), schedule(1, unitB, "MONDAY 12:00 13:00"), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schedule.length()").value(4));

        // Trocar um horário por outro que se sobrepõe ao antigo funciona.
        sendJson(put(schedule), schedule(2, unitA, "MONDAY 09:00 11:00", "TUESDAY 08:00 12:00"), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schedule.length()").value(3))
                .andExpect(jsonPath("$.schedule[0].endsAt").value("11:00"));

        // Sair da unidade apaga os horários nela.
        sendJson(patch(PROFESSIONALS + "/" + id), "{'version': 3, 'unitIds': ['%s']}".formatted(unitA), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schedule.length()").value(2));
        sendJson(put(schedule), schedule(4, unitB, "SUNDAY 09:00 12:00"), ADMIN)
                .andExpect(status().isBadRequest());
    }

    @Test
    void databaseRefusesOverlappingPeriods() throws Exception {
        String id = createProfessional(unitA);
        String insert = "INSERT INTO work_schedule VALUES (?::uuid, ?::uuid, 'MONDAY', ?::time, ?::time)";
        jdbc.update(insert, id, unitA, "09:00", "12:00");
        jdbc.update(insert, id, unitA, "12:00", "13:00");
        assertThatThrownBy(() -> jdbc.update(insert, id, unitA, "10:00", "11:00"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void managerEditsOnlyWhatBelongsToTheirUnit() throws Exception {
        String[] manager = managerOf(unitA);
        String mine = createProfessional(unitA);
        String shared = createProfessional(unitA, unitB);
        String other = createProfessional(unitB);

        send(get(PROFESSIONALS), manager).andExpect(jsonPath("$.totalItems").value(2));
        send(get(PROFESSIONALS + "/" + other), manager).andExpect(status().isNotFound());
        sendJson(patch(PROFESSIONALS + "/" + mine), "{'version': 0, 'name': 'Novo nome'}", manager)
                .andExpect(status().isOk());
        sendJson(
                        patch(PROFESSIONALS + "/" + mine),
                        "{'version': 1, 'unitIds': ['%s', '%s']}".formatted(unitA, unitB),
                        manager)
                .andExpect(status().isForbidden());
        sendJson(post(PROFESSIONALS), "{'name': 'X', 'bond': 'EMPLOYEE', 'unitIds': ['%s']}".formatted(unitB), manager)
                .andExpect(status().isForbidden());

        // Quem atua também em outra unidade: o cadastro não, os horários daqui sim.
        send(get(PROFESSIONALS + "/" + shared), manager)
                .andExpect(jsonPath("$.editable").value(false));
        sendJson(patch(PROFESSIONALS + "/" + shared), "{'version': 0, 'active': false}", manager)
                .andExpect(status().isForbidden());
        sendJson(put(PROFESSIONALS + "/" + shared + "/schedule"), schedule(0, unitB, "MONDAY 09:00 12:00"), manager)
                .andExpect(status().isForbidden());
        sendJson(put(PROFESSIONALS + "/" + shared + "/schedule"), schedule(0, unitA, "MONDAY 09:00 12:00"), manager)
                .andExpect(status().isOk());
    }

    @Test
    void receptionistReadsWithoutContactAndCannotEdit() throws Exception {
        String id = create(
                PROFESSIONALS,
                "{'name': 'Caio', 'bond': 'EMPLOYEE', 'phone': '11988887777', 'email': 'c@teste.local', 'unitIds': ['%s']}"
                        .formatted(unitA));
        String[] receptionist = {"professional:read@" + unitA, "schedule-block:manage@" + unitA};
        send(get(PROFESSIONALS + "/" + id), receptionist)
                .andExpect(jsonPath("$.name").value("Caio"))
                .andExpect(jsonPath("$.phone").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.email").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.editable").value(false));
        sendJson(patch(PROFESSIONALS + "/" + id), "{'version': 0}", receptionist).andExpect(status().isForbidden());
        sendJson(put(PROFESSIONALS + "/" + id + "/schedule"), schedule(0, unitA), receptionist)
                .andExpect(status().isForbidden());
        sendJson(post(PROFESSIONALS), "{'name': 'X', 'bond': 'EMPLOYEE', 'unitIds': ['%s']}".formatted(unitA), receptionist)
                .andExpect(status().isForbidden());
        create(BLOCKS, block(unitA, id, "2027-03-01T09:00", "2027-03-01T10:00"), receptionist);

        send(get(PROFESSIONALS), "catalog:read").andExpect(status().isForbidden());
        send(get(BLOCKS), "catalog:read").andExpect(status().isForbidden());
    }

    @Test
    void blocksUseTheLocalTimeOfTheUnit() throws Exception {
        String id = createProfessional(unitA, unitB);
        create(BLOCKS, block(unitB, id, "2027-03-01T09:00", "2027-03-01T10:00"));
        String holiday = create(BLOCKS, block(unitA, null, "2027-04-21T00:00", "2027-04-22T00:00"));

        // 9h em Manaus são 13h em UTC.
        send(
                        get(BLOCKS)
                                .param("professionalId", id)
                                .param("from", "2027-03-01T13:59:00Z")
                                .param("to", "2027-03-02T00:00:00Z"),
                        ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].startsAt").value("2027-03-01T09:00"))
                .andExpect(jsonPath("$.items[0].professional.id").value(id));
        send(get(BLOCKS).param("professionalId", id).param("from", "2027-03-01T14:00:00Z"), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(holiday))
                .andExpect(jsonPath("$.items[0].professional").doesNotHaveJsonPath());

        send(delete(BLOCKS + "/" + holiday), "schedule-block:manage@" + unitB).andExpect(status().isNotFound());
        send(delete(BLOCKS + "/" + holiday), "schedule-block:manage@" + unitA).andExpect(status().isNoContent());
        send(get(BLOCKS).param("unitId", unitA), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(0));
        send(get("/api/v1/audit-logs").param("entityId", unitA), ADMIN)
                .andExpect(jsonPath("$.items[0].action").value("unit.block_deleted"))
                .andExpect(jsonPath("$.items[0].changes.startsAt.after").value("2027-04-21T00:00"));
    }

    @Test
    void refusesInvalidBlocks() throws Exception {
        String elsewhere = createProfessional(unitB);
        String[] invalid = {
            block(unitA, null, "2027-03-01T10:00", "2027-03-01T10:00"),
            block(unitA, null, "2027-03-01T10:00", "2029-03-01T10:00"),
            block(unitA, elsewhere, "2027-03-01T10:00", "2027-03-01T11:00"),
            "{'unitId': '%s'}".formatted(unitA)
        };
        for (String json : invalid) {
            sendJson(post(BLOCKS), json, ADMIN).andExpect(status().isBadRequest());
        }
        sendJson(
                        post(BLOCKS),
                        block(unitB, null, "2027-03-01T10:00", "2027-03-01T11:00"),
                        "schedule-block:manage@" + unitA)
                .andExpect(status().isForbidden());
    }

    @Test
    void professionalBlocksOnlyTheirOwnSchedule() throws Exception {
        String userId = createStaffUser(unitA);
        String mine = create(
                PROFESSIONALS,
                "{'name': 'Gabi', 'bond': 'EMPLOYEE', 'userId': '%s', 'unitIds': ['%s']}".formatted(userId, unitA));
        String colleague = createProfessional(unitA);
        String theirs = create(BLOCKS, block(unitA, colleague, "2027-03-01T09:00", "2027-03-01T10:00"));
        String holiday = create(BLOCKS, block(unitA, null, "2027-04-21T00:00", "2027-04-22T00:00"));
        String[] own = {"appointment:own@" + unitA, "schedule-block:own@" + unitA};

        actorId = userId;
        String created = create(BLOCKS, block(unitA, mine, "2027-03-02T09:00", "2027-03-02T10:00"), own);
        send(get(BLOCKS).param("professionalId", mine), own)
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].id").value(created))
                .andExpect(jsonPath("$.items[1].id").value(holiday));
        send(get(BLOCKS).param("professionalId", colleague), own).andExpect(status().isForbidden());
        send(get(BLOCKS), own).andExpect(status().isForbidden());
        for (String target : new String[] {colleague, null}) {
            sendJson(post(BLOCKS), block(unitA, target, "2027-03-02T09:00", "2027-03-02T10:00"), own)
                    .andExpect(status().isForbidden());
        }
        sendJson(post(BLOCKS), block(unitA, mine, "2027-03-03T09:00", "2027-03-03T10:00"), "appointment:own@" + unitA)
                .andExpect(status().isForbidden());
        for (String id : new String[] {theirs, holiday}) {
            send(delete(BLOCKS + "/" + id), own).andExpect(status().isNotFound());
        }
        send(delete(BLOCKS + "/" + created), "schedule-block:own@" + unitB).andExpect(status().isNotFound());
        send(delete(BLOCKS + "/" + created), own).andExpect(status().isNoContent());
    }

    private static String[] managerOf(String unitId) {
        return new String[] {
            "professional:read@" + unitId,
            "professional:manage@" + unitId,
            "schedule-block:manage@" + unitId,
            "user:read@" + unitId
        };
    }

    private static String block(String unitId, String professionalId, String startsAt, String endsAt) {
        String professional = professionalId == null ? "" : "'professionalId': '%s',".formatted(professionalId);
        return "{%s 'unitId': '%s', 'startsAt': '%s', 'endsAt': '%s', 'reason': 'Folga'}"
                .formatted(professional, unitId, startsAt, endsAt);
    }

    /** Cada período no formato "MONDAY 09:00 12:00". */
    private static String schedule(long version, String unitId, String... periods) {
        String list = Arrays.stream(periods)
                .map(period -> period.split(" "))
                .map(parts -> "{'day': '%s', 'startsAt': '%s', 'endsAt': '%s'}".formatted((Object[]) parts))
                .toList()
                .toString();
        return "{'version': %d, 'unitId': '%s', 'periods': %s}".formatted(version, unitId, list);
    }

    private String createProfessional(String... unitIds) throws Exception {
        return create(
                PROFESSIONALS,
                "{'name': 'Profissional', 'bond': 'EMPLOYEE', 'unitIds': ['%s']}".formatted(String.join("', '", unitIds)));
    }

    private String createStaffUser(String unitId) throws Exception {
        return create(
                "/api/v1/users",
                "{'name': 'Usuária', 'email': '%s@teste.local', 'roles': [{'role': 'PROFESSIONAL', 'unitId': '%s'}]}"
                        .formatted(UUID.randomUUID(), unitId));
    }

    private String createUnit(String timeZone) throws Exception {
        return create(
                "/api/v1/units", "{'name': '%s', 'timeZone': '%s'}".formatted(unique("Unidade"), timeZone));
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
