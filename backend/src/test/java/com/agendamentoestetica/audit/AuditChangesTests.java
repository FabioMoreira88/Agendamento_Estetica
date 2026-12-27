package com.agendamentoestetica.audit;

import static org.assertj.core.api.Assertions.assertThat;

import com.agendamentoestetica.audit.AuditEntry.Change;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AuditChangesTests {

    @Test
    void keepsOnlyWhatChanged() {
        assertThat(AuditChanges.between(Map.of("name", "A", "active", true), Map.of("name", "B", "active", true)))
                .containsExactly(Map.entry("name", new Change("A", "B")));
    }

    @Test
    void recordsRemovedValues() {
        Map<String, Object> after = new HashMap<>();
        after.put("phone", null);
        assertThat(AuditChanges.between(Map.of("phone", "1133334444"), after))
                .containsExactly(Map.entry("phone", new Change("1133334444", null)));
    }

    @Test
    void creationSkipsEmptyFields() {
        Map<String, Object> after = new HashMap<>();
        after.put("name", "A");
        after.put("phone", null);
        assertThat(AuditChanges.created(after)).containsOnlyKeys("name");
    }
}
