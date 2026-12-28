package com.agendamentoestetica.notifications.service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Os avisos que não respondem a nada que acabou de acontecer só saem das 8h às 20h, no fuso da unidade. */
public final class ContactHours {

    private static final LocalTime FIRST = LocalTime.of(8, 0);
    private static final LocalTime LAST = LocalTime.of(20, 0);

    private ContactHours() {}

    public static boolean allow(Instant now, ZoneId zone) {
        LocalTime time = now.atZone(zone).toLocalTime();
        return !time.isBefore(FIRST) && !time.isAfter(LAST);
    }

    /** Quando lembrar de um atendimento. Se cair fora do horário, adianta para o último momento permitido. */
    public static Instant reminderTime(Instant startsAt, int hoursBefore, ZoneId zone) {
        ZonedDateTime due = startsAt.minus(Duration.ofHours(hoursBefore)).atZone(zone);
        if (due.toLocalTime().isBefore(FIRST)) {
            return due.toLocalDate().minusDays(1).atTime(LAST).atZone(zone).toInstant();
        }
        if (due.toLocalTime().isAfter(LAST)) {
            return due.toLocalDate().atTime(LAST).atZone(zone).toInstant();
        }
        return due.toInstant();
    }
}
