package com.agendamentoestetica.scheduling.dto;

import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import java.time.Instant;

/** O bastante para contar os agendamentos de cada dia. */
public record BookedStart(Instant startsAt, AppointmentStatus status) {}
