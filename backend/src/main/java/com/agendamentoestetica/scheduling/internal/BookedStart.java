package com.agendamentoestetica.scheduling.internal;

import java.time.Instant;

/** O bastante para contar os agendamentos de cada dia. */
record BookedStart(Instant startsAt, AppointmentStatus status) {}
