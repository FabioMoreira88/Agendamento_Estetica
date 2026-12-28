package com.agendamentoestetica.scheduling.internal;

import java.time.Instant;

/** Período que inclui o início e exclui o fim. */
record TimeSpan(Instant start, Instant end) {

    boolean overlaps(TimeSpan other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }
}
