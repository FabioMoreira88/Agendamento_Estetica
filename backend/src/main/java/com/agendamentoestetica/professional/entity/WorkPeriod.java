package com.agendamentoestetica.professional.entity;

import com.agendamentoestetica.professional.WorkWeek;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.UUID;

/** Período de trabalho que se repete toda semana, no horário local da unidade. */
@Embeddable
public record WorkPeriod(
        @Column(nullable = false) UUID unitId,
        @Enumerated(EnumType.STRING) @Column(name = "day_of_week", nullable = false, columnDefinition = "varchar")
                DayOfWeek day,
        @Column(nullable = false) LocalTime startsAt,
        @Column(nullable = false) LocalTime endsAt) {

    public static final Comparator<WorkPeriod> BY_TIME =
            Comparator.comparing(WorkPeriod::day).thenComparing(WorkPeriod::startsAt);

    public static WorkWeek weekIn(UUID unitId, Collection<WorkPeriod> schedule) {
        return new WorkWeek(schedule.stream()
                .filter(period -> period.unitId().equals(unitId))
                .map(period -> new WorkWeek.Period(period.day(), period.startsAt(), period.endsAt()))
                .toList());
    }

    /** Períodos encostados, como 9h às 12h e 12h às 18h, não se sobrepõem. */
    public boolean overlaps(WorkPeriod other) {
        return day == other.day && startsAt.isBefore(other.endsAt) && other.startsAt.isBefore(endsAt);
    }
}
