package com.agendamentoestetica.scheduling.internal;

import java.time.Instant;
import java.util.List;

/** Tentativa de encaixar os serviços a partir de um horário. Sem itens, {@code problem} diz o que impediu. */
record Plan(List<PlannedItem> items, String problem) {

    static Plan of(List<PlannedItem> items) {
        return new Plan(items, null);
    }

    static Plan refused(String problem) {
        return new Plan(List.of(), problem);
    }

    boolean fits() {
        return problem == null;
    }

    Instant startsAt() {
        return items.getFirst().startsAt();
    }

    Instant endsAt() {
        return items.getLast().endsAt();
    }
}
