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

    /**
     * Só os nomes dos campos alterados. Use para dados pessoais: a auditoria nunca é apagada, então os valores
     * impediriam atender a um pedido de eliminação da LGPD.
     */
    public static Map<String, Change> withoutValues(Map<String, Change> changes) {
        Map<String, Change> names = new LinkedHashMap<>();
        changes.keySet().forEach(field -> names.put(field, new Change(null, null)));
        return names;
    }
}
