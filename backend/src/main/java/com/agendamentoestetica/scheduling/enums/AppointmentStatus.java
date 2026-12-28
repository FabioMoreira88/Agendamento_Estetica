package com.agendamentoestetica.scheduling.enums;

import java.util.EnumSet;
import java.util.Set;

public enum AppointmentStatus {
    PENDING,
    CONFIRMED,
    /** O cliente chegou e está sendo atendido. */
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    NO_SHOW;

    public Set<AppointmentStatus> next() {
        return switch (this) {
            case PENDING -> EnumSet.of(CONFIRMED, IN_PROGRESS, CANCELLED, NO_SHOW);
            case CONFIRMED -> EnumSet.of(IN_PROGRESS, CANCELLED, NO_SHOW);
            case IN_PROGRESS -> EnumSet.of(COMPLETED);
            case COMPLETED, CANCELLED, NO_SHOW -> EnumSet.noneOf(AppointmentStatus.class);
        };
    }

    public boolean occupiesTime() {
        return this != CANCELLED && this != NO_SHOW;
    }

    /** Antes do check-in ainda é possível remarcar. */
    public boolean isOpen() {
        return this == PENDING || this == CONFIRMED;
    }
}
