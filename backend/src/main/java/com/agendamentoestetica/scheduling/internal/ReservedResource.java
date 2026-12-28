package com.agendamentoestetica.scheduling.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.Instant;
import java.util.UUID;

/** Sala ou equipamento reservado para um serviço. Repete o período para que o banco recuse sobreposições. */
@Embeddable
record ReservedResource(
        @Column(nullable = false) UUID resourceId,
        @Column(nullable = false) Instant startsAt,
        @Column(nullable = false) Instant busyUntil,
        @Column(nullable = false) boolean occupies) {

    ReservedResource released() {
        return new ReservedResource(resourceId, startsAt, busyUntil, false);
    }
}
