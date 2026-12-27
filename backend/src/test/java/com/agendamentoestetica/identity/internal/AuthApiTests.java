package com.agendamentoestetica.identity.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class AuthApiTests {

    private static final String PASSWORD = "senha-original-123";
    private static final String NEW_PASSWORD = "senha-trocada-456";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private RoleAssignmentRepository assignments;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private PasswordService passwords;

    @Autowired
    private AccessTokens accessTokens;

    private UUID userId;
    private String email;
    private String address;

    @BeforeEach
    void createUser() {
        email = "pessoa-" + UUID.randomUUID() + "@teste.local";
        // Um endereço por teste, para que as falhas de um não bloqueiem o outro.
        address = UUID.randomUUID().toString();
        AppUser user = new AppUser("Pessoa de Teste", email, null);
        user.setPasswordHash(encoder.encode(PASSWORD));
        userId = users.saveAndFlush(user).getId();
    }

    // Login

    @Test
    void firstAdminCanLogInAndHasEveryPermission() throws Exception {
        String token = accessToken(login(IntegrationTest.ADMIN_EMAIL, IntegrationTest.ADMIN_PASSWORD, "WEB"));
        call(get("/api/v1/me"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access.length()").value(1))
                .andExpect(jsonPath("$.access[0].role").value("ADMIN"))
                .andExpect(jsonPath("$.access[0].unitId").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.access[0].permissions.length()").value(5));
        call(get("/api/v1/units"), token).andExpect(status().isOk());
    }

    @Test
    void webReceivesTheRefreshTokenOnlyInAProtectedCookie() throws Exception {
        login(email.toUpperCase(), PASSWORD, "WEB")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.refreshToken").doesNotHaveJsonPath())
                .andExpect(cookie().httpOnly("refresh_token", true))
                .andExpect(cookie().secure("refresh_token", true))
                .andExpect(cookie().sameSite("refresh_token", "Strict"))
                .andExpect(cookie().path("refresh_token", "/api/v1/auth"))
                .andExpect(cookie().maxAge("refresh_token", 7 * 24 * 3600));
    }

    @Test
    void mobileReceivesTheRefreshTokenInTheBody() throws Exception {
        login(email, PASSWORD, "MOBILE")
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(cookie().doesNotExist("refresh_token"));
    }

    @Test
    void failuresDoNotRevealWhoHasAnAccount() throws Exception {
        String wrongPassword = body(login(email, "senha-errada", "WEB").andExpect(status().isUnauthorized()));
        String unknown = body(login("ninguem@teste.local", PASSWORD, "WEB").andExpect(status().isUnauthorized()));
        deactivate();
        String inactive = body(login(email, PASSWORD, "WEB").andExpect(status().isUnauthorized()));

        assertThat(wrongPassword).contains("INVALID_CREDENTIALS").isEqualTo(unknown).isEqualTo(inactive);
    }

    @Test
    void locksTheAccountAfterFiveWrongPasswords() throws Exception {
        for (int i = 0; i < 5; i++) {
            login(email, "senha-errada", "WEB").andExpect(status().isUnauthorized());
        }
        login(email, PASSWORD, "WEB")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_ATTEMPTS"));
    }

    @Test
    void successClearsTheFailureCount() throws Exception {
        for (int round = 0; round < 2; round++) {
            for (int i = 0; i < 4; i++) {
                login(email, "senha-errada", "WEB").andExpect(status().isUnauthorized());
            }
            login(email, PASSWORD, "WEB").andExpect(status().isOk());
        }
    }

    @Test
    void simultaneousGuessesDoNotExceedTheLimit() throws Exception {
        List<Integer> statuses = inParallel(12, () -> login(email, "senha-errada", "WEB")
                .andReturn()
                .getResponse()
                .getStatus());
        assertThat(statuses).filteredOn(status -> status == 401).hasSize(5);
        assertThat(statuses).filteredOn(status -> status == 429).hasSize(7);
    }

    // Token de acesso

    @Test
    void rejectsExpiredForgedAndMalformedTokens() throws Exception {
        String valid = accessToken(login(email, PASSWORD, "WEB"));
        UUID sessionId = sessionId();
        Instant past = Instant.now().minusSeconds(3600);
        String expired = accessTokens.issue(userId, sessionId, past.minusSeconds(900), past);

        call(get("/api/v1/me"), valid).andExpect(status().isOk());
        for (String token : List.of(expired, valid.substring(0, valid.lastIndexOf('.') + 1) + "AAAA", "abc")) {
            call(get("/api/v1/me"), token)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        }
    }

    @Test
    void deactivationTakesEffectImmediately() throws Exception {
        ResultActions login = login(email, PASSWORD, "MOBILE");
        String token = accessToken(login);
        String refresh = refreshToken(login);
        deactivate();

        call(get("/api/v1/me"), token).andExpect(status().isUnauthorized());
        refresh(refresh).andExpect(status().isUnauthorized());
    }

    @Test
    void roleInOneUnitDoesNotGrantCompanyWideAccess() throws Exception {
        UUID unitId = UUID.randomUUID();
        jdbc.update(
                "INSERT INTO unit (id, name, time_zone, active, version, created_at, updated_at)"
                        + " VALUES (?, ?, 'America/Sao_Paulo', true, 0, now(), now())",
                unitId,
                "Unidade " + unitId);
        assignments.save(new RoleAssignment(userId, RoleCode.MANAGER, unitId));
        String token = accessToken(login(email, PASSWORD, "WEB"));

        call(get("/api/v1/me"), token)
                .andExpect(jsonPath("$.access[0].unitId").value(unitId.toString()))
                .andExpect(jsonPath("$.access[0].permissions[0]").value("audit:read"));
        call(get("/api/v1/audit-logs"), token).andExpect(status().isForbidden());
    }

    // Renovação

    @Test
    void refreshRotatesTheToken() throws Exception {
        String first = refreshToken(login(email, PASSWORD, "MOBILE"));
        ResultActions renewed = refresh(first).andExpect(status().isOk());
        String second = refreshToken(renewed);

        assertThat(second).isNotEqualTo(first);
        call(get("/api/v1/me"), accessToken(renewed)).andExpect(status().isOk());
        refresh(second).andExpect(status().isOk());
    }

    @Test
    void webRefreshesWithTheCookie() throws Exception {
        Cookie cookie = login(email, PASSWORD, "WEB").andReturn().getResponse().getCookie("refresh_token");
        mvc.perform(post("/api/v1/auth/refresh").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("refresh_token"))
                .andExpect(jsonPath("$.refreshToken").doesNotHaveJsonPath());
    }

    @Test
    void reusingAnOldTokenEndsTheSession() throws Exception {
        String old = refreshToken(login(email, PASSWORD, "MOBILE"));
        ResultActions renewed = refresh(old);
        jdbc.update("UPDATE user_session SET refreshed_at = now() - interval '1 minute' WHERE user_id = ?", userId);

        refresh(old).andExpect(status().isUnauthorized());
        refresh(refreshToken(renewed)).andExpect(status().isUnauthorized());
        call(get("/api/v1/me"), accessToken(renewed)).andExpect(status().isUnauthorized());
    }

    @Test
    void twoTabsMayRefreshAtTheSameTime() throws Exception {
        String token = refreshToken(login(email, PASSWORD, "MOBILE"));
        List<MockHttpServletResponse> responses =
                inParallel(2, () -> refresh(token).andReturn().getResponse());

        assertThat(responses).allMatch(response -> response.getStatus() == 200);
        List<String> renewed = responses.stream()
                .map(AuthApiTests::content)
                .filter(body -> body.contains("refreshToken"))
                .toList();
        assertThat(renewed).hasSize(1);
        refresh(JsonPath.read(renewed.getFirst(), "$.refreshToken")).andExpect(status().isOk());
    }

    @Test
    void expiredSessionCannotBeRefreshed() throws Exception {
        ResultActions login = login(email, PASSWORD, "MOBILE");
        jdbc.update("UPDATE user_session SET expires_at = now() - interval '1 second' WHERE user_id = ?", userId);

        refresh(refreshToken(login)).andExpect(status().isUnauthorized());
        call(get("/api/v1/me"), accessToken(login)).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidRefreshTokensAreRejected() throws Exception {
        mvc.perform(post("/api/v1/auth/refresh")).andExpect(status().isUnauthorized());
        refresh("sem-ponto").andExpect(status().isUnauthorized());
        refresh("nao-e-uuid.segredo").andExpect(status().isUnauthorized());
        login(email, PASSWORD, "MOBILE");
        refresh(sessionId() + ".segredo-errado").andExpect(status().isUnauthorized());
    }

    @Test
    void logoutEndsOnlyThatSession() throws Exception {
        ResultActions other = login(email, PASSWORD, "WEB");
        ResultActions current = login(email, PASSWORD, "WEB");

        mvc.perform(post("/api/v1/auth/logout").cookie(current.andReturn().getResponse().getCookie("refresh_token")))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("refresh_token", 0));
        call(get("/api/v1/me"), accessToken(current)).andExpect(status().isUnauthorized());
        call(get("/api/v1/me"), accessToken(other)).andExpect(status().isOk());
    }

    // Senha

    @Test
    void linkSetsThePasswordOnceAndEndsAllSessions() throws Exception {
        String oldSession = accessToken(login(email, PASSWORD, "WEB"));
        String link = passwords.issueLink(userId).token();

        setPassword(link, "curta")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].message").value("deve ter entre 10 e 128 caracteres"));
        setPassword(link, NEW_PASSWORD).andExpect(status().isNoContent());
        setPassword(link, "outra-senha-789")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_LINK"));

        call(get("/api/v1/me"), oldSession).andExpect(status().isUnauthorized());
        login(email, PASSWORD, "WEB").andExpect(status().isUnauthorized());
        login(email, NEW_PASSWORD, "WEB").andExpect(status().isOk());
    }

    @Test
    void newLinkInvalidatesTheOldOneAndExpiredLinksFail() throws Exception {
        String first = passwords.issueLink(userId).token();
        String second = passwords.issueLink(userId).token();
        setPassword(first, NEW_PASSWORD).andExpect(status().isBadRequest());

        jdbc.update("UPDATE user_token SET expires_at = now() - interval '1 second' WHERE user_id = ?", userId);
        setPassword(second, NEW_PASSWORD).andExpect(status().isBadRequest());
    }

    @Test
    void linkWorksOnlyOnceEvenInParallel() throws Exception {
        String link = passwords.issueLink(userId).token();
        List<Integer> statuses = inParallel(
                4, () -> setPassword(link, NEW_PASSWORD).andReturn().getResponse().getStatus());
        assertThat(statuses).filteredOn(status -> status == 204).hasSize(1);
        assertThat(statuses).filteredOn(status -> status == 400).hasSize(3);
    }

    @Test
    void changingThePasswordKeepsOnlyTheCurrentSession() throws Exception {
        String other = accessToken(login(email, PASSWORD, "WEB"));
        String current = accessToken(login(email, PASSWORD, "WEB"));

        changePassword(current, "senha-errada")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        changePassword(current, PASSWORD).andExpect(status().isNoContent());

        call(get("/api/v1/me"), current).andExpect(status().isOk());
        call(get("/api/v1/me"), other).andExpect(status().isUnauthorized());
        login(email, NEW_PASSWORD, "WEB").andExpect(status().isOk());
    }

    // Perfil

    @Test
    void profileEditIsAuditedWithoutPersonalData() throws Exception {
        String token = accessToken(login(email, PASSWORD, "WEB"));
        call(json(patch("/api/v1/me"), "{\"version\": 0, \"phone\": \"(11) 95555-1234\"}"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pessoa de Teste"))
                .andExpect(jsonPath("$.phone").value("(11) 95555-1234"))
                .andExpect(jsonPath("$.version").value(1));
        call(json(patch("/api/v1/me"), "{\"version\": 0, \"name\": \"Outro\"}"), token)
                .andExpect(status().isConflict());

        List<String> changes = jdbc.queryForList(
                "SELECT changes::text FROM audit_log WHERE entity_id = ? AND actor_id = ? AND action = 'user.updated'",
                String.class,
                userId,
                userId);
        assertThat(changes).singleElement().asString().contains("phone").doesNotContain("95555");
    }

    @Test
    void secretsAreNotStoredInPlainText() throws Exception {
        String refresh = refreshToken(login(email, PASSWORD, "MOBILE"));
        String link = passwords.issueLink(userId).token();

        assertThat(jdbc.queryForObject("SELECT password_hash FROM app_user WHERE id = ?", String.class, userId))
                .startsWith("$argon2id$");
        assertThat(jdbc.queryForObject(
                        "SELECT refresh_token_hash FROM user_session WHERE user_id = ?", String.class, userId))
                .doesNotContain(refresh.substring(refresh.indexOf('.') + 1));
        assertThat(jdbc.queryForObject("SELECT token_hash FROM user_token WHERE user_id = ?", String.class, userId))
                .isNotEqualTo(link);
    }

    private ResultActions login(String email, String password, String client) throws Exception {
        String body = "{\"email\": \"%s\", \"password\": \"%s\", \"client\": \"%s\"}"
                .formatted(email, password, client);
        return mvc.perform(json(post("/api/v1/auth/login"), body).with(request -> {
            request.setRemoteAddr(address);
            return request;
        }));
    }

    private ResultActions refresh(String token) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/refresh"), "{\"refreshToken\": \"" + token + "\"}"));
    }

    private ResultActions setPassword(String link, String password) throws Exception {
        return mvc.perform(json(
                post("/api/v1/auth/password"),
                "{\"token\": \"%s\", \"password\": \"%s\"}".formatted(link, password)));
    }

    private ResultActions changePassword(String token, String currentPassword) throws Exception {
        return call(
                json(
                        put("/api/v1/me/password"),
                        "{\"currentPassword\": \"%s\", \"newPassword\": \"%s\"}"
                                .formatted(currentPassword, NEW_PASSWORD)),
                token);
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String accessToken(ResultActions result) throws Exception {
        return JsonPath.read(body(result), "$.accessToken");
    }

    private static String refreshToken(ResultActions result) throws Exception {
        return JsonPath.read(body(result), "$.refreshToken");
    }

    private static String body(ResultActions result) {
        return content(result.andReturn().getResponse());
    }

    private static String content(MockHttpServletResponse response) {
        return new String(response.getContentAsByteArray(), java.nio.charset.StandardCharsets.UTF_8);
    }

    private UUID sessionId() {
        return jdbc.queryForObject("SELECT id FROM user_session WHERE user_id = ?", UUID.class, userId);
    }

    private void deactivate() {
        jdbc.update("UPDATE app_user SET active = false WHERE id = ?", userId);
    }

    private static <T> List<T> inParallel(int times, Callable<T> task) throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(times)) {
            List<Future<T>> futures = executor.invokeAll(java.util.Collections.nCopies(times, task));
            List<T> results = new java.util.ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get());
            }
            return results;
        }
    }
}
