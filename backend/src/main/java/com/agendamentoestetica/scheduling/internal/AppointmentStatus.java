package com.agendamentoestetica.scheduling.internal;

import java.util.EnumSet;
import java.util.Set;

enum AppointmentStatus {
    PENDING,
    CONFIRMED,
    /** O cliente chegou e está sendo atendido. */
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    NO_SHOW;

    Set<AppointmentStatus> next() {
        return switch (this) {
            case PENDING -> EnumSet.of(CONFIRMED, IN_PROGRESS, CANCELLED, NO_SHOW);
            case CONFIRMED -> EnumSet.of(IN_PROGRESS, CANCELLED, NO_SHOW);
            case IN_PROGRESS -> EnumSet.of(COMPLETED);
            case COMPLETED, CANCELLED, NO_SHOW -> EnumSet.noneOf(AppointmentStatus.class);
        };
    }

    boolean occupiesTime() {
        return this != CANCELLED && this != NO_SHOW;
    }

    /** Antes do check-in ainda é possível remarcar. */
    boolean isOpen() {
        return this == PENDING || this == CONFIRMED;
    }
}
