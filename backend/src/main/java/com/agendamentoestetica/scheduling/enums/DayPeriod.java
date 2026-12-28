package com.agendamentoestetica.scheduling.enums;

import java.time.LocalTime;

/** Parte do dia que o cliente prefere. */
public enum DayPeriod {
    ANY(LocalTime.MIN, LocalTime.MAX),
    MORNING(LocalTime.MIN, LocalTime.of(12, 0)),
    AFTERNOON(LocalTime.of(12, 0), LocalTime.of(18, 0)),
    EVENING(LocalTime.of(18, 0), LocalTime.MAX);

    private final LocalTime from;
    private final LocalTime to;

    DayPeriod(LocalTime from, LocalTime to) {
        this.from = from;
        this.to = to;
    }

    public boolean includes(LocalTime start) {
        return !start.isBefore(from) && start.isBefore(to);
    }
}
