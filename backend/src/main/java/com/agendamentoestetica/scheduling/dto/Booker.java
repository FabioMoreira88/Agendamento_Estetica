package com.agendamentoestetica.scheduling.dto;

import java.util.Set;
import java.util.UUID;

/**
 * Quem marca ou remarca.
 *
 * @param client se foi o próprio cliente, e a recepção ainda vai confirmar
 * @param busyRecords cadastros que não podem ter outro atendimento no horário. Vazio quando a equipe permitiu
 */
public record Booker(boolean client, Set<UUID> busyRecords) {

    public static Booker staff(UUID clientId, boolean allowClientOverlap) {
        return new Booker(false, allowClientOverlap ? Set.of() : Set.of(clientId));
    }

    public static Booker client(Set<UUID> records) {
        return new Booker(true, records);
    }
}
