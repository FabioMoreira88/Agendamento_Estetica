package com.agendamentoestetica.scheduling.dto;

import java.time.Instant;
import java.util.List;

/** Tentativa de encaixar os serviços a partir de um horário. Sem itens, {@code problem} diz o que impediu. */
public record Plan(List<PlannedItem> items, String problem) {

    public static Plan of(List<PlannedItem> items) {
        return new Plan(items, null);
    }

    public static Plan refused(String problem) {
        return new Plan(List.of(), problem);
    }

    public boolean fits() {
        return problem == null;
    }

    public Instant startsAt() {
        return items.getFirst().startsAt();
    }

    public Instant endsAt() {
        return items.getLast().endsAt();
    }
}
