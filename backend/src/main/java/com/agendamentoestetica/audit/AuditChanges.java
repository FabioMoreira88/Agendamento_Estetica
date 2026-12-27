package com.agendamentoestetica.audit;

import com.agendamentoestetica.audit.AuditEntry.Change;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Compara dois estados de um registro e devolve só o que mudou. */
public final class AuditChanges {

    private AuditChanges() {}

    public static Map<String, Change> created(Map<String, Object> after) {
        return between(Map.of(), after);
    }

    public static Map<String, Change> between(Map<String, Object> before, Map<String, Object> after) {
        Map<String, Change> changes = new LinkedHashMap<>();
        after.forEach((field, value) -> {
            Object previous = before.get(field);
            if (!Objects.equals(previous, value)) {
                changes.put(field, new Change(previous, value));
            }
        });
        return changes;
    }
}
