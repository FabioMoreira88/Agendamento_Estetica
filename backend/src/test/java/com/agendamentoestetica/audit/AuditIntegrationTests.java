package com.agendamentoestetica.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class AuditIntegrationTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AuditTrail audit;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void failedActionLeavesNoRecord() {
        UUID entityId = UUID.randomUUID();
        transaction.executeWithoutResult(status -> {
            audit.record(entry(entityId));
            status.setRollbackOnly();
        });
        assertThat(count(entityId)).isZero();
    }

    @Test
    void refusesToRecordOutsideATransaction() {
        AuditEntry entry = entry(UUID.randomUUID());
        assertThatThrownBy(() -> audit.record(entry)).isInstanceOf(IllegalTransactionStateException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"UPDATE audit_log SET action = 'x'", "DELETE FROM audit_log", "TRUNCATE audit_log"})
    void databaseRefusesToChangeHistory(String sql) {
        UUID entityId = UUID.randomUUID();
        transaction.executeWithoutResult(status -> audit.record(entry(entityId)));

        assertThatThrownBy(() -> jdbc.execute(sql))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("só aceita inclusões");
        assertThat(count(entityId)).isOne();
    }

    @Test
    void searchFiltersAndSortsNewestFirst() throws Exception {
        UUID entityId = UUID.randomUUID();
        transaction.executeWithoutResult(status -> audit.record(entry(entityId, "first")));
        transaction.executeWithoutResult(status -> audit.record(entry(entityId, "second")));
        transaction.executeWithoutResult(status -> audit.record(entry(UUID.randomUUID())));

        mvc.perform(get("/api/v1/audit-logs")
                        .param("entityId", entityId.toString())
                        .param("from", "2020-01-01T00:00:00Z")
                        .param("size", "1")
                        .with(user(UUID.randomUUID().toString())
                                .authorities(new SimpleGrantedAuthority("audit:read"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].action").value("second"))
                .andExpect(jsonPath("$.items[0].changes.name.after").value("novo"));
    }

    @Test
    void searchRequiresPermission() throws Exception {
        mvc.perform(get("/api/v1/audit-logs")
                        .with(user(UUID.randomUUID().toString())
                                .authorities(new SimpleGrantedAuthority("unit:manage"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    private Integer count(UUID entityId) {
        return jdbc.queryForObject("SELECT count(*) FROM audit_log WHERE entity_id = ?", Integer.class, entityId);
    }

    private static AuditEntry entry(UUID entityId) {
        return entry(entityId, "test");
    }

    private static AuditEntry entry(UUID entityId, String action) {
        return new AuditEntry(
                action, "test", entityId, null, Map.of("name", new AuditEntry.Change("antigo", "novo")));
    }
}
