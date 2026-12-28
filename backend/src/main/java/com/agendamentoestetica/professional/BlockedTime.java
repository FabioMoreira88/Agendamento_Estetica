package com.agendamentoestetica.professional;

import java.time.Instant;
import java.util.UUID;

/** Bloqueio da agenda. Sem profissional, vale para a unidade inteira. */
public record BlockedTime(UUID professionalId, Instant startsAt, Instant endsAt) {}
