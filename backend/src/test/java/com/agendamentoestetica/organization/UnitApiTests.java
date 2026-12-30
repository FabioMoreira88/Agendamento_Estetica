package com.agendamentoestetica.organization;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@IntegrationTest
class UnitApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private UUID adminId;

    @BeforeEach
    void findAdmin() {
        adminId = jdbc.queryForObject(
                "SELECT id FROM app_user WHERE email = ?::citext", UUID.class, IntegrationTest.ADMIN_EMAIL);
    }

    @Test
    void createsAndReadsAUnit() throws Exception {
        String name = uniqueName();
        String id = create(name);

        send(get("/api/v1/units/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.timeZone").value("America/Sao_Paulo"))
                .andExpect(jsonPath("$.address.city").value("São Paulo"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void eachUnitHasItsOwnColor() throws Exception {
        String id = create(uniqueName());
        send(get("/api/v1/units/" + id)).andExpect(jsonPath("$.color").value("PURPLE"));

        send(patch("/api/v1/units/" + id), "{\"version\": 0, \"color\": \"BLUE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.color").value("BLUE"));
        send(patch("/api/v1/units/" + id), "{\"version\": 1, \"phone\": \"\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.color").value("BLUE"));
        send(patch("/api/v1/units/" + id), "{\"version\": 1, \"color\": \"#0268a5\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void reportsEveryInvalidFieldInPortuguese() throws Exception {
        send(post("/api/v1/units"), """
                {"name": " ", "timeZone": "-03:00", "address": {"postalCode": "123"}}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields[*].field")
                        .value(containsInAnyOrder("name", "timeZone", "address.postalCode")))
                .andExpect(jsonPath("$.fields[?(@.field == 'name')].message").value("não deve estar em branco"));
    }

    @Test
    void malformedJsonUsesTheStandardError() throws Exception {
        send(post("/api/v1/units"), "{").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code")
                .value("INVALID_REQUEST"));
    }

    @Test
    void namesAreUniqueIgnoringCase() throws Exception {
        String name = uniqueName();
        create(name);
        send(post("/api/v1/units"), body(name.toUpperCase()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.detail").value("Já existe uma unidade com este nome."));
    }

    @Test
    void updateChangesOnlyTheGivenFieldsAndIsAudited() throws Exception {
        String name = uniqueName();
        String id = create(name);

        send(patch("/api/v1/units/" + id), "{\"version\": 0, \"active\": false, \"phone\": \"\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.phone").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.version").value(1));

        send(get("/api/v1/audit-logs").param("entityId", id))
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].action").value("unit.updated"))
                .andExpect(jsonPath("$.items[0].actorId").value(adminId.toString()))
                .andExpect(jsonPath("$.items[0].changes.length()").value(2))
                .andExpect(jsonPath("$.items[0].changes.active.before").value(true))
                .andExpect(jsonPath("$.items[0].changes.active.after").value(false))
                .andExpect(jsonPath("$.items[1].action").value("unit.created"));
    }

    @Test
    void refusesToOverwriteSomeoneElsesEdit() throws Exception {
        String id = create(uniqueName());
        send(patch("/api/v1/units/" + id), "{\"version\": 0, \"phone\": \"11 95555-0000\"}")
                .andExpect(status().isOk());
        send(patch("/api/v1/units/" + id), "{\"version\": 0, \"phone\": \"11 96666-0000\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"));
    }

    @Test
    void listFiltersByStatusAndLimitsPageSize() throws Exception {
        String id = create(uniqueName());
        send(patch("/api/v1/units/" + id), "{\"version\": 0, \"active\": false}").andExpect(status().isOk());

        send(get("/api/v1/units").param("active", "true").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == '" + id + "')]").isEmpty());
        send(get("/api/v1/units").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("size"));
    }

    @Test
    void unknownUnitIsNotFound() throws Exception {
        send(get("/api/v1/units/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void everyOperationRequiresPermission() throws Exception {
        String path = "/api/v1/units/" + UUID.randomUUID();
        for (MockHttpServletRequestBuilder request : new MockHttpServletRequestBuilder[] {
            get("/api/v1/units"), get(path), post("/api/v1/units").content(body("X")), patch(path).content("{\"version\": 0}")
        }) {
            mvc.perform(request.contentType(MediaType.APPLICATION_JSON).with(userWith("audit:read")))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
    }

    private String create(String name) throws Exception {
        String response = send(post("/api/v1/units"), body(name))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(userWith("unit:manage", "audit:read")));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private RequestPostProcessor userWith(String... authorities) {
        return user(adminId.toString())
                .authorities(java.util.Arrays.stream(authorities)
                        .map(SimpleGrantedAuthority::new)
                        .toList());
    }

    private static String uniqueName() {
        return "Unidade " + UUID.randomUUID();
    }

    private static String body(String name) {
        return """
                {
                  "name": "%s",
                  "phone": "(11) 3333-4444",
                  "timeZone": "America/Sao_Paulo",
                  "address": {"postalCode": "01310-100", "city": "São Paulo", "state": "SP"}
                }""".formatted(name);
    }
}
