package com.agendamentoestetica.scheduling.dto;

import java.time.Instant;

/** Período que inclui o início e exclui o fim. */
public record TimeSpan(Instant start, Instant end) {

    public boolean overlaps(TimeSpan other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }
}
