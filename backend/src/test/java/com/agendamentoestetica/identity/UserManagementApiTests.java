package com.agendamentoestetica.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.agendamentoestetica.identity.entity.AppUser;
import com.agendamentoestetica.identity.entity.RoleAssignment;
import com.agendamentoestetica.identity.enums.ClientType;
import com.agendamentoestetica.identity.enums.RoleCode;
import com.agendamentoestetica.identity.repository.AppUserRepository;
import com.agendamentoestetica.identity.repository.RoleAssignmentRepository;
import com.agendamentoestetica.identity.service.SessionService;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class UserManagementApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private RoleAssignmentRepository assignments;

    @Autowired
    private SessionService sessions;

    private UUID unitA;
    private UUID unitB;
    private Person admin;
    private Person managerA;

    private record Person(UUID id, String token) {}

    private record Grant(RoleCode role, UUID unitId) {}

    @BeforeEach
    void createPeople() {
        unitA = createUnit(true);
        unitB = createUnit(true);
        admin = person("Admin", new Grant(RoleCode.ADMIN, null));
        managerA = person("Gerente A", new Grant(RoleCode.MANAGER, unitA));
    }

    // Cadastro

    @Test
    void adminInvitesSomeoneWhoThenSetsAPasswordAndLogsIn() throws Exception {
        String email = email();
        String created = body(send(admin, post("/api/v1/users"), user(email, new Grant(RoleCode.RECEPTIONIST, unitA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.passwordSet").value(false))
                .andExpect(jsonPath("$.editable").value(true))
                .andExpect(jsonPath("$.roles[0].role").value("RECEPTIONIST"))
                .andExpect(jsonPath("$.roles[0].unitName").value("Unidade " + unitA)));
        String id = JsonPath.read(created, "$.id");
        String link = JsonPath.read(
                body(send(admin, post("/api/v1/users/" + id + "/access-link")).andExpect(status().isCreated())),
                "$.token");

        mvc.perform(json(
                        post("/api/v1/auth/password"),
                        "{\"token\": \"%s\", \"password\": \"senha-do-convite\"}".formatted(link)))
                .andExpect(status().isNoContent());
        String login = body(mvc.perform(json(
                        post("/api/v1/auth/login"),
                        "{\"email\": \"%s\", \"password\": \"senha-do-convite\", \"client\": \"WEB\"}"
                                .formatted(email)))
                .andExpect(status().isOk()));
        send(new Person(null, JsonPath.read(login, "$.accessToken")), get("/api/v1/me"))
                .andExpect(jsonPath("$.units.length()").value(1))
                .andExpect(jsonPath("$.units[0].id").value(unitA.toString()));
    }

    @Test
    void rejectsRepeatedEmailAndInvalidRoles() throws Exception {
        String email = email();
        Grant role = new Grant(RoleCode.PROFESSIONAL, unitA);
        send(admin, post("/api/v1/users"), user(email, role)).andExpect(status().isCreated());
        send(admin, post("/api/v1/users"), user(email.toUpperCase(), role))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe um usuário com este e-mail."));

        send(admin, post("/api/v1/users"), user("invalido", role)).andExpect(status().isBadRequest());
        send(admin, post("/api/v1/users"), user(email())).andExpect(status().isBadRequest());
        for (Grant invalid : List.of(
                new Grant(RoleCode.ADMIN, unitA),
                new Grant(RoleCode.CLIENT, unitA),
                new Grant(RoleCode.PROFESSIONAL, UUID.randomUUID()),
                new Grant(RoleCode.PROFESSIONAL, createUnit(false)))) {
            send(admin, post("/api/v1/users"), user(email(), invalid)).andExpect(status().isBadRequest());
        }
    }

    @Test
    void deactivationEndsSessionsAndLinksForGood() throws Exception {
        Person target = person("Alvo", new Grant(RoleCode.PROFESSIONAL, unitA));
        String link = JsonPath.read(
                body(send(admin, post("/api/v1/users/" + target.id() + "/access-link"))), "$.token");

        send(admin, patch("/api/v1/users/" + target.id()), "{\"version\": 0, \"active\": false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        send(target, get("/api/v1/me")).andExpect(status().isUnauthorized());
        send(admin, post("/api/v1/users/" + target.id() + "/access-link")).andExpect(status().isConflict());

        send(admin, patch("/api/v1/users/" + target.id()), "{\"version\": 1, \"active\": true}")
                .andExpect(status().isOk());
        send(target, get("/api/v1/me")).andExpect(status().isUnauthorized());
        mvc.perform(json(
                        post("/api/v1/auth/password"),
                        "{\"token\": \"%s\", \"password\": \"senha-qualquer-1\"}".formatted(link)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchIgnoresAccentsAndTreatsWildcardsAsText() throws Exception {
        String mark = UUID.randomUUID().toString().substring(0, 8);
        Person joao = person("João " + mark, new Grant(RoleCode.PROFESSIONAL, unitA));
        person("Maria " + mark, new Grant(RoleCode.PROFESSIONAL, unitB));

        send(admin, get("/api/v1/users").param("search", "JOAO " + mark))
                .andExpect(jsonPath("$.items[*].id").value(contains(joao.id().toString())));
        send(admin, get("/api/v1/users").param("search", mark).param("unitId", unitB.toString()))
                .andExpect(jsonPath("$.totalItems").value(1));
        send(admin, get("/api/v1/users").param("search", "%" + mark))
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    // Alcance do gerente

    @Test
    void managerSeesOnlyPeopleFromTheirUnit() throws Exception {
        Person inA = person("Pessoa A", new Grant(RoleCode.PROFESSIONAL, unitA));
        Person inB = person("Pessoa B", new Grant(RoleCode.PROFESSIONAL, unitB));
        Person both = person(
                "Pessoa AB", new Grant(RoleCode.PROFESSIONAL, unitA), new Grant(RoleCode.PROFESSIONAL, unitB));

        send(managerA, get("/api/v1/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id")
                        .value(containsInAnyOrder(
                                managerA.id().toString(), inA.id().toString(), both.id().toString())))
                .andExpect(jsonPath("$.items[?(@.editable == true)].id").value(contains(inA.id().toString())));
        send(managerA, get("/api/v1/users").param("unitId", unitB.toString()))
                .andExpect(jsonPath("$.totalItems").value(0));
        send(managerA, get("/api/v1/users/" + inB.id())).andExpect(status().isNotFound());
        send(managerA, get("/api/v1/users/" + both.id())).andExpect(status().isOk());
    }

    @Test
    void managerEditsOnlyStaffWhoWorkExclusivelyInTheirUnit() throws Exception {
        Person inA = person("Pessoa A", new Grant(RoleCode.RECEPTIONIST, unitA));
        Person inB = person("Pessoa B", new Grant(RoleCode.RECEPTIONIST, unitB));
        Person both = person(
                "Pessoa AB", new Grant(RoleCode.PROFESSIONAL, unitA), new Grant(RoleCode.PROFESSIONAL, unitB));
        Person otherManager = person("Outro gerente", new Grant(RoleCode.MANAGER, unitA));

        assertManage(managerA, inA, 200, 201);
        assertManage(managerA, inB, 404, 404);
        assertManage(managerA, both, 403, 403);
        assertManage(managerA, otherManager, 403, 403);
        assertManage(managerA, admin, 404, 404);
    }

    @Test
    void managerCannotGrantMoreThanTheirReach() throws Exception {
        send(managerA, post("/api/v1/users"), user(email(), new Grant(RoleCode.PROFESSIONAL, unitA)))
                .andExpect(status().isCreated());
        Person target = person("Alvo", new Grant(RoleCode.PROFESSIONAL, unitA));
        for (Grant excessive : List.of(
                new Grant(RoleCode.ADMIN, null),
                new Grant(RoleCode.MANAGER, unitA),
                new Grant(RoleCode.PROFESSIONAL, unitB),
                new Grant(RoleCode.PROFESSIONAL, null))) {
            send(managerA, post("/api/v1/users"), user(email(), excessive)).andExpect(status().isForbidden());
            send(managerA, put("/api/v1/users/" + target.id() + "/roles"), roles(0, excessive))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void companyWideManagerStillCannotTouchManagersOrAdmins() throws Exception {
        Person manager = person("Gerente geral", new Grant(RoleCode.MANAGER, null));
        assertManage(manager, managerA, 403, 403);
        assertManage(manager, admin, 403, 403);
        send(manager, post("/api/v1/users"), user(email(), new Grant(RoleCode.ADMIN, null)))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffWithoutPermissionAreRefusedEverywhere() throws Exception {
        for (RoleCode role : List.of(RoleCode.RECEPTIONIST, RoleCode.PROFESSIONAL, RoleCode.CLIENT)) {
            Person person = person("Sem acesso", new Grant(role, null));
            String target = "/api/v1/users/" + managerA.id();
            send(person, get("/api/v1/me")).andExpect(status().isOk());
            for (MockHttpServletRequestBuilder request : List.of(
                    get("/api/v1/users"),
                    get(target),
                    json(post("/api/v1/users"), user(email(), new Grant(RoleCode.CLIENT, null))),
                    json(patch(target), "{\"version\": 0}"),
                    json(put(target + "/roles"), roles(0, new Grant(RoleCode.CLIENT, null))),
                    post(target + "/access-link"),
                    get("/api/v1/roles"),
                    get("/api/v1/permissions"),
                    json(put("/api/v1/roles/MANAGER/permissions"), "{\"version\": 0, \"permissions\": []}"),
                    get("/api/v1/units"),
                    get("/api/v1/audit-logs"))) {
                send(person, request).andExpect(status().isForbidden());
            }
        }
    }

    @Test
    void managerReadsOnlyTheirUnitsAuditLog() throws Exception {
        Person inA = person("Pessoa A", new Grant(RoleCode.PROFESSIONAL, unitA));
        Person inB = person("Pessoa B", new Grant(RoleCode.PROFESSIONAL, unitB));
        send(admin, post("/api/v1/users/" + inA.id() + "/access-link"));
        send(admin, post("/api/v1/users/" + inB.id() + "/access-link"));

        send(managerA, get("/api/v1/audit-logs").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].entityId").value(inA.id().toString()))
                .andExpect(jsonPath("$.items[0].entityName").value("Pessoa A"))
                .andExpect(jsonPath("$.items[0].actorName").value("Admin"));
        send(managerA, get("/api/v1/audit-logs").param("unitId", unitB.toString()))
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    // Perfis de um usuário

    @Test
    void newRolesTakeEffectOnTheNextCall() throws Exception {
        Person target = person("Alvo", new Grant(RoleCode.PROFESSIONAL, unitA));
        send(target, get("/api/v1/users")).andExpect(status().isForbidden());

        send(admin, put("/api/v1/users/" + target.id() + "/roles"), roles(0, new Grant(RoleCode.MANAGER, unitB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0].role").value("MANAGER"));
        send(target, get("/api/v1/users")).andExpect(status().isOk());

        send(admin, put("/api/v1/users/" + target.id() + "/roles"), roles(0, new Grant(RoleCode.ADMIN, null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"));
    }

    @Test
    void simultaneousRoleChangesDoNotOverwriteEachOther() throws Exception {
        Person target = person("Alvo", new Grant(RoleCode.PROFESSIONAL, unitA));
        String path = "/api/v1/users/" + target.id() + "/roles";
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> results = Stream.of(RoleCode.RECEPTIONIST, RoleCode.MANAGER)
                    .map(role -> executor.submit(() -> send(admin, put(path), roles(0, new Grant(role, unitB)))
                            .andReturn()
                            .getResponse()
                            .getStatus()))
                    .toList();
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(200, 409);
        }
        assertThat(assignments.findByUserId(target.id())).hasSize(1);
    }

    @Test
    void nobodyChangesTheirOwnAccess() throws Exception {
        send(admin, put("/api/v1/users/" + admin.id() + "/roles"), roles(0, new Grant(RoleCode.CLIENT, null)))
                .andExpect(status().isForbidden());
        send(admin, patch("/api/v1/users/" + admin.id()), "{\"version\": 0, \"active\": false}")
                .andExpect(status().isForbidden());
    }

    @Test
    void twoAdminsRemovingEachOtherLeaveOne() throws Exception {
        Person other = person("Outro admin", new Grant(RoleCode.ADMIN, null));
        List<UUID> bystanders = jdbc.queryForList(
                """
                UPDATE app_user SET active = false
                WHERE active AND id NOT IN (?, ?)
                  AND id IN (SELECT user_id FROM role_assignment WHERE role_code = 'ADMIN')
                RETURNING id""",
                UUID.class,
                admin.id(),
                other.id());
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<Integer> first = executor.submit(() -> deactivate(admin, other));
            Future<Integer> second = executor.submit(() -> deactivate(other, admin));
            assertThat(List.of(first.get(), second.get())).filteredOn(status -> status == 200).hasSize(1);
            assertThat(jdbc.queryForObject(
                            "SELECT count(*) FROM app_user WHERE active AND id IN (?, ?)",
                            Integer.class,
                            admin.id(),
                            other.id()))
                    .isOne();
        } finally {
            bystanders.forEach(id -> jdbc.update("UPDATE app_user SET active = true WHERE id = ?", id));
        }
    }

    // Permissões dos perfis

    @Test
    void permissionChangesApplyImmediatelyAndAreAudited() throws Exception {
        Person professional = person("Profissional", new Grant(RoleCode.PROFESSIONAL, unitA));
        int version = roleVersion("PROFESSIONAL");
        try {
            send(admin, put("/api/v1/roles/PROFESSIONAL/permissions"), permissions(version, "user:read"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.permissions").value(contains("user:read")))
                    .andExpect(jsonPath("$.version").value(version + 1));
            send(professional, get("/api/v1/users")).andExpect(status().isOk());
            send(admin, put("/api/v1/roles/PROFESSIONAL/permissions"), permissions(version))
                    .andExpect(status().isConflict());
            send(admin, get("/api/v1/audit-logs").param("entityType", "role"))
                    .andExpect(jsonPath("$.items[0].changes.PROFESSIONAL.after").value(contains("user:read")));
        } finally {
            send(admin, put("/api/v1/roles/PROFESSIONAL/permissions"), permissions(roleVersion("PROFESSIONAL")));
        }
        send(professional, get("/api/v1/users")).andExpect(status().isForbidden());
    }

    @Test
    void theAdminDecidesWhatEveryClientMayDo() throws Exception {
        Person client = person("Cliente", new Grant(RoleCode.CLIENT, null));
        send(client, get("/api/v1/users")).andExpect(status().isForbidden());
        send(client, get("/api/v1/me")).andExpect(jsonPath("$.units.length()").value(0));
        send(admin, put("/api/v1/roles/CLIENT/permissions"), permissions(roleVersion("CLIENT"), "role:manage"))
                .andExpect(status().isBadRequest());
        try {
            send(admin, put("/api/v1/roles/CLIENT/permissions"), permissions(roleVersion("CLIENT"), "user:read"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.permissions").value(contains("user:read")));
            send(client, get("/api/v1/users")).andExpect(status().isOk());
            send(client, get("/api/v1/me")).andExpect(jsonPath("$.units").isNotEmpty());
            send(client, put("/api/v1/roles/CLIENT/permissions"), permissions(roleVersion("CLIENT")))
                    .andExpect(status().isForbidden());
        } finally {
            send(admin, put("/api/v1/roles/CLIENT/permissions"), permissions(roleVersion("CLIENT")));
        }
        send(client, get("/api/v1/users")).andExpect(status().isForbidden());
    }

    @Test
    void protectsFixedRolesAndAdminOnlyPermissions() throws Exception {
        send(admin, put("/api/v1/roles/ADMIN/permissions"), permissions(0)).andExpect(status().isConflict());
        int version = roleVersion("MANAGER");
        send(admin, put("/api/v1/roles/MANAGER/permissions"), permissions(version, "role:manage"))
                .andExpect(status().isBadRequest());
        send(admin, put("/api/v1/roles/MANAGER/permissions"), permissions(version, "inexistente"))
                .andExpect(status().isBadRequest());
        send(managerA, put("/api/v1/roles/MANAGER/permissions"), permissions(version)).andExpect(status()
                .isForbidden());
    }

    @Test
    void rolesTellWhichOnesTheCallerMayAssign() throws Exception {
        send(admin, get("/api/v1/roles"))
                .andExpect(jsonPath("$[?(@.assignable == true)].code").value(hasItem("ADMIN")));
        send(managerA, get("/api/v1/roles"))
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[?(@.assignable == true)].code").value(not(hasItem("MANAGER"))));
    }

    private void assertManage(Person actor, Person target, int editStatus, int linkStatus) throws Exception {
        send(actor, patch("/api/v1/users/" + target.id()), "{\"version\": 0, \"phone\": \"11 95555-0000\"}")
                .andExpect(status().is(editStatus));
        send(actor, post("/api/v1/users/" + target.id() + "/access-link")).andExpect(status().is(linkStatus));
    }

    private int deactivate(Person actor, Person target) throws Exception {
        return send(actor, patch("/api/v1/users/" + target.id()), "{\"version\": 0, \"active\": false}")
                .andReturn()
                .getResponse()
                .getStatus();
    }

    private int roleVersion(String code) {
        return jdbc.queryForObject("SELECT version FROM role WHERE code = ?", Integer.class, code);
    }

    private UUID createUnit(boolean active) {
        UUID id = UUID.randomUUID();
        jdbc.update(
                "INSERT INTO unit (id, name, time_zone, active, version, created_at, updated_at)"
                        + " VALUES (?, ?, 'America/Sao_Paulo', ?, 0, now(), now())",
                id,
                "Unidade " + id,
                active);
        return id;
    }

    private Person person(String name, Grant... grants) {
        UUID id = users.saveAndFlush(new AppUser(name, email(), null)).getId();
        for (Grant grant : grants) {
            assignments.saveAndFlush(new RoleAssignment(id, grant.role(), grant.unitId()));
        }
        return new Person(id, sessions.start(id, ClientType.WEB, null).accessToken());
    }

    private ResultActions send(Person person, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + person.token()));
    }

    private ResultActions send(Person person, MockHttpServletRequestBuilder request, String body) throws Exception {
        return send(person, json(request, body));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String body(ResultActions result) {
        return new String(result.andReturn().getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
    }

    private static String email() {
        return UUID.randomUUID() + "@teste.local";
    }

    private static String user(String email, Grant... grants) {
        return "{\"name\": \"Pessoa\", \"email\": \"%s\", \"roles\": %s}".formatted(email, toJson(grants));
    }

    private static String roles(int version, Grant... grants) {
        return "{\"version\": %d, \"roles\": %s}".formatted(version, toJson(grants));
    }

    private static String permissions(int version, String... codes) {
        return "{\"version\": %d, \"permissions\": [%s]}"
                .formatted(
                        version,
                        Arrays.stream(codes).map(code -> '"' + code + '"').collect(Collectors.joining(",")));
    }

    private static String toJson(Grant... grants) {
        return Arrays.stream(grants)
                .map(grant -> grant.unitId() == null
                        ? "{\"role\": \"%s\"}".formatted(grant.role())
                        : "{\"role\": \"%s\", \"unitId\": \"%s\"}".formatted(grant.role(), grant.unitId()))
                .collect(Collectors.joining(",", "[", "]"));
    }
}
