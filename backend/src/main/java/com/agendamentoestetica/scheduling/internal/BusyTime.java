package com.agendamentoestetica.scheduling.internal;

import java.time.Instant;
import java.util.UUID;

/** Período ocupado de um profissional, de uma sala ou de um equipamento. */
record BusyTime(UUID ownerId, Instant startsAt, Instant busyUntil) {}
