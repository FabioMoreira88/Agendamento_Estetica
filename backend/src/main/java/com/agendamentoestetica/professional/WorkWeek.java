package com.agendamentoestetica.professional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

/** Períodos de trabalho em uma unidade, repetidos toda semana no horário local. */
public record WorkWeek(List<Period> periods) {

    public record Period(DayOfWeek day, LocalTime startsAt, LocalTime endsAt) {}

    public WorkWeek {
        periods = periods.stream()
                .sorted(Comparator.comparing(Period::day).thenComparing(Period::startsAt))
                .toList();
    }

    /** Se o intervalo inteiro é de trabalho. Períodos encostados contam como um só. */
    public boolean covers(ZoneId zone, Instant start, Instant end) {
        LocalDateTime from = LocalDateTime.ofInstant(start, zone);
        LocalDateTime to = LocalDateTime.ofInstant(end, zone);
        if (!from.toLocalDate().equals(to.toLocalDate())) {
            return false;
        }
        LocalTime covered = from.toLocalTime();
        for (Period period : periods) {
            if (period.day() == from.getDayOfWeek()
                    && !period.startsAt().isAfter(covered)
                    && period.endsAt().isAfter(covered)) {
                covered = period.endsAt();
            }
        }
        return !covered.isBefore(to.toLocalTime()) && covered.isAfter(from.toLocalTime());
    }
}
