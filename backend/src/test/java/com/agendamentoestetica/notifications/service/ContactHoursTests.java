package com.agendamentoestetica.notifications.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ContactHoursTests {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    @ParameterizedTest
    @CsvSource({
        // Dentro do horário, a antecedência é exata.
        "2027-03-10T14:00, 24, 2027-03-09T14:00",
        // De madrugada, adianta para a noite anterior.
        "2027-03-10T09:00, 2, 2027-03-09T20:00",
        // Tarde da noite, adianta para as 20h.
        "2027-03-10T21:30, 24, 2027-03-09T20:00",
    })
    void theReminderIsNeverLaterThanAsked(LocalDateTime startsAt, int hours, LocalDateTime expected) {
        assertThat(ContactHours.reminderTime(at(startsAt), hours, ZONE)).isEqualTo(at(expected));
    }

    @Test
    void nobodyIsContactedAtNight() {
        assertThat(ContactHours.allow(at(LocalDateTime.parse("2027-03-10T07:59")), ZONE)).isFalse();
        assertThat(ContactHours.allow(at(LocalDateTime.parse("2027-03-10T08:00")), ZONE)).isTrue();
        assertThat(ContactHours.allow(at(LocalDateTime.parse("2027-03-10T20:01")), ZONE)).isFalse();
    }

    private static Instant at(LocalDateTime local) {
        return local.atZone(ZONE).toInstant();
    }
}
