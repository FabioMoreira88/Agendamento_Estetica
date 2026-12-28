package com.agendamentoestetica.scheduling.dto;

import java.time.Instant;
import java.util.UUID;

/** Período ocupado de um profissional, de uma sala ou de um equipamento. */
public record BusyTime(UUID ownerId, Instant startsAt, Instant busyUntil) {}
