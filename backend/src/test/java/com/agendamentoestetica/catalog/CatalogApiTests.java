package com.agendamentoestetica.catalog;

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
class CatalogApiTests {

    private static final String[] ADMIN = {
        "catalog:read", "catalog:manage", "resource:manage", "unit:manage", "audit:read"
    };

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String actorId;
    private String categoryId;
    private String roomTypeId;

    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        categoryId = create("/api/v1/service-categories", named("Categoria"));
        roomTypeId = create("/api/v1/resource-types", named("Sala"));
    }

    @Test
    void createsAServiceAndHidesInternalValuesFromTheTeam() throws Exception {
        String id = createService(unique("Limpeza de pele"));

        send(get("/api/v1/services/" + id), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category.id").value(categoryId))
                .andExpect(jsonPath("$.durationMinutes").value(60))
                .andExpect(jsonPath("$.bufferMinutes").value(10))
                .andExpect(jsonPath("$.price").value(149.9))
                .andExpect(jsonPath("$.costs.commissionType").value("PERCENT"))
                .andExpect(jsonPath("$.resourceTypes[0].id").value(roomTypeId));
        send(get("/api/v1/services/" + id), "catalog:read@" + UUID.randomUUID())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(149.9))
                .andExpect(jsonPath("$.costs").doesNotHaveJsonPath());
        send(get("/api/v1/services").param("categoryId", categoryId).param("search", "LIMPEZA"), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(id));
    }

    @Test
    void updatesOnlyTheGivenFieldsAndAuditsThem() throws Exception {
        String id = createService(unique("Massagem"));
        sendJson(patch("/api/v1/services/" + id), """
                {"version": 0, "price": 180, "costs": {"estimatedCost": 20.5}, "resourceTypeIds": []}""", ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.durationMinutes").value(60))
                .andExpect(jsonPath("$.costs.commissionType").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.resourceTypes").isEmpty());
        sendJson(patch("/api/v1/services/" + id), "{\"version\": 0, \"price\": 1}", ADMIN)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"));

        send(get("/api/v1/audit-logs").param("entityId", id), ADMIN)
                .andExpect(jsonPath("$.items[0].changes.length()").value(5))
                .andExpect(jsonPath("$.items[0].changes.price.before").value(149.9))
                .andExpect(jsonPath("$.items[0].changes.price.after").value(180.0));
        // O mesmo preço com outra escala não é uma mudança.
        sendJson(patch("/api/v1/services/" + id), "{\"version\": 1, \"price\": 180.0}", ADMIN)
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void refusesInvalidValues() throws Exception {
        String template = """
                {"name": "%s", "categoryId": "%s", "durationMinutes": %s, "price": %s, "costs": %s}""";
        String[][] invalid = {
            {"2", "10", "{}"},
            {"60", "-1", "{}"},
            {"60", "10.999", "{}"},
            {"60", "10", "{\"commissionType\": \"PERCENT\", \"commissionValue\": 100.01}"},
            {"60", "10", "{\"commissionType\": \"FIXED\"}"},
            {"60", "10", "{\"commissionValue\": 5}"}
        };
        for (String[] values : invalid) {
            String json = template.formatted(unique("X"), categoryId, values[0], values[1], values[2]);
            sendJson(post("/api/v1/services"), json, ADMIN).andExpect(status().isBadRequest());
        }
        String unknownCategory = template.formatted(unique("X"), UUID.randomUUID(), "60", "10", "{}");
        sendJson(post("/api/v1/services"), unknownCategory, ADMIN).andExpect(status().isBadRequest());
    }

    @Test
    void labelsInUseCannotBeDeactivated() throws Exception {
        String serviceId = createService(unique("Drenagem"));
        String off = "{\"version\": 0, \"active\": false}";
        sendJson(patch("/api/v1/service-categories/" + categoryId), off, ADMIN).andExpect(status().isConflict());
        sendJson(patch("/api/v1/resource-types/" + roomTypeId), off, ADMIN).andExpect(status().isConflict());

        sendJson(patch("/api/v1/services/" + serviceId), off, ADMIN).andExpect(status().isOk());
        sendJson(patch("/api/v1/service-categories/" + categoryId), off, ADMIN).andExpect(status().isOk());
        sendJson(patch("/api/v1/resource-types/" + roomTypeId), off, ADMIN).andExpect(status().isOk());
        // Reativar o serviço exige que tudo o que ele usa esteja ativo.
        sendJson(patch("/api/v1/services/" + serviceId), "{\"version\": 1, \"active\": true}", ADMIN)
                .andExpect(status().isBadRequest());
    }

    @Test
    void namesAreUniqueIgnoringCase() throws Exception {
        String name = unique("Peeling");
        createService(name);
        sendJson(post("/api/v1/services"), serviceJson(name.toUpperCase()), ADMIN).andExpect(status().isConflict());
        String category = unique("Corporal");
        create("/api/v1/service-categories", "{\"name\": \"%s\"}".formatted(category));
        sendJson(post("/api/v1/service-categories"), "{\"name\": \"%s\"}".formatted(category.toUpperCase()), ADMIN)
                .andExpect(status().isConflict());
    }

    @Test
    void resourcesBelongToAUnit() throws Exception {
        String mine = createUnit();
        String other = createUnit();
        String myRoom = create("/api/v1/resources", resourceJson(mine, "Sala 1"));
        String otherRoom = create("/api/v1/resources", resourceJson(other, "Sala 1"));
        sendJson(post("/api/v1/resources"), resourceJson(mine, "SALA 1"), ADMIN).andExpect(status().isConflict());

        String[] manager = {"catalog:read@" + mine, "resource:manage@" + mine};
        send(get("/api/v1/resources"), manager)
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(myRoom));
        send(get("/api/v1/resources").param("unitId", other), manager)
                .andExpect(jsonPath("$.totalItems").value(0));
        sendJson(post("/api/v1/resources"), resourceJson(other, "Sala 2"), manager).andExpect(status().isForbidden());
        String rename = "{\"version\": 0, \"name\": \"Sala azul\"}";
        sendJson(patch("/api/v1/resources/" + otherRoom), rename, manager).andExpect(status().isNotFound());
        sendJson(patch("/api/v1/resources/" + myRoom), rename, manager)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sala azul"));
        send(get("/api/v1/resources").param("unitId", other), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void everyOperationRequiresPermission() throws Exception {
        for (String path : new String[] {"service-categories", "resource-types", "services", "resources"}) {
            send(get("/api/v1/" + path), "user:read").andExpect(status().isForbidden());
        }
        String unitManager = "catalog:manage@" + UUID.randomUUID();
        String update = "{\"version\": 0}";
        for (String path : new String[] {"service-categories", "resource-types"}) {
            sendJson(post("/api/v1/" + path), named("X"), "catalog:read", unitManager).andExpect(status().isForbidden());
            sendJson(patch("/api/v1/" + path + "/" + categoryId), update, "catalog:read", unitManager)
                    .andExpect(status().isForbidden());
        }
        sendJson(post("/api/v1/services"), serviceJson("X"), "catalog:read", unitManager)
                .andExpect(status().isForbidden());
        sendJson(patch("/api/v1/services/" + UUID.randomUUID()), update, "catalog:read", unitManager)
                .andExpect(status().isForbidden());
        sendJson(post("/api/v1/resources"), resourceJson(UUID.randomUUID().toString(), "X"), "catalog:manage")
                .andExpect(status().isForbidden());
        sendJson(patch("/api/v1/resources/" + UUID.randomUUID()), update, "catalog:manage")
                .andExpect(status().isForbidden());
    }

    private String createService(String name) throws Exception {
        return create("/api/v1/services", serviceJson(name));
    }

    private String serviceJson(String name) {
        return """
                {"name": "%s", "categoryId": "%s", "durationMinutes": 60, "bufferMinutes": 10, "price": 149.9,
                 "costs": {"commissionType": "PERCENT", "commissionValue": 40}, "resourceTypeIds": ["%s"]}"""
                .formatted(name, categoryId, roomTypeId);
    }

    private String resourceJson(String unitId, String name) {
        return "{\"unitId\": \"%s\", \"typeId\": \"%s\", \"name\": \"%s\"}".formatted(unitId, roomTypeId, name);
    }

    private String createUnit() throws Exception {
        return create(
                "/api/v1/units",
                "{\"name\": \"%s\", \"timeZone\": \"America/Sao_Paulo\"}".formatted(unique("Unidade")));
    }

    private static String named(String prefix) {
        return "{\"name\": \"%s\"}".formatted(unique(prefix));
    }

    private static String unique(String prefix) {
        return prefix + " " + UUID.randomUUID();
    }

    private String create(String path, String json) throws Exception {
        String response = sendJson(post(path), json, ADMIN)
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

    private ResultActions sendJson(MockHttpServletRequestBuilder request, String json, String... authorities)
            throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(json), authorities);
    }
}
