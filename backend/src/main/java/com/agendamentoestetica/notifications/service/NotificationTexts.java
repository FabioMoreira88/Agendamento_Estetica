package com.agendamentoestetica.notifications.service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Textos dos avisos. Nunca citam o serviço nem o nome do pacote: o aviso aparece na tela bloqueada, e o procedimento é
 * um dado sensível.
 */
public final class NotificationTexts {

    private static final Locale PT_BR = Locale.of("pt", "BR");
    private static final DateTimeFormatter MOMENT =
            DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM, 'às' HH:mm", PT_BR);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d 'de' MMMM", PT_BR);

    private NotificationTexts() {}

    public static String moment(Instant instant, ZoneId zone) {
        return MOMENT.format(instant.atZone(zone));
    }

    public static String day(LocalDate day) {
        return DAY.format(day);
    }

    public static String money(BigDecimal amount) {
        // O formato usa espaços que alguns leitores de e-mail não mostram.
        return NumberFormat.getCurrencyInstance(PT_BR).format(amount).replace('\u00a0', ' ');
    }
}
