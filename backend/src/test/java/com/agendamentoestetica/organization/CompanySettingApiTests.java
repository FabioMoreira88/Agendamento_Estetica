package com.agendamentoestetica.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class CompanySettingApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String adminId;

    @BeforeEach
    void findAdmin() {
        adminId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
    }

    @Test
    void theChoiceReachesTheProfileAndTheAudit() throws Exception {
        expectInProfile(true);
        long before = countAudited();
        try {
            change("{\"commissionsEnabled\": false}", "unit:manage").andExpect(status().isOk());
            expectInProfile(false);
            // Repetir a mesma escolha não é uma mudança.
            change("{\"commissionsEnabled\": false}", "unit:manage").andExpect(status().isOk());
            assertThat(countAudited()).isEqualTo(before + 1);
        } finally {
            change("{\"commissionsEnabled\": true}", "unit:manage").andExpect(status().isOk());
        }
        expectInProfile(true);
    }

    @Test
    void onlyWhoManagesTheCompanyChangesIt() throws Exception {
        change("{\"commissionsEnabled\": false}", "commission:manage").andExpect(status().isForbidden());
        change("{}", "unit:manage").andExpect(status().isBadRequest());
        expectInProfile(true);
    }

    private long countAudited() {
        return jdbc.queryForObject(
                "SELECT count(*) FROM audit_log WHERE action = 'company.settings_changed'", Long.class);
    }

    private void expectInProfile(boolean enabled) throws Exception {
        mvc.perform(get("/api/v1/me").with(jwt().jwt(token -> token.subject(adminId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commissionsEnabled").value(enabled));
    }

    private ResultActions change(String json, String authority) throws Exception {
        return mvc.perform(put("/api/v1/company-settings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .with(user(adminId).authorities(new SimpleGrantedAuthority(authority))));
    }
}
