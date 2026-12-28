package com.agendamentoestetica.reports.service;

import com.agendamentoestetica.reports.enums.ReportColumnKind;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Valores escritos como no Brasil, para o PDF. */
final class ReportText {

    static final Locale BRAZIL = Locale.of("pt", "BR");

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DAY_AND_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ReportText() {}

    static String format(Object value, ReportColumnKind kind) {
        if (value == null) {
            return "";
        }
        return switch (kind) {
            case TEXT -> value.toString();
            case DATE -> DAY.format((LocalDate) value);
            case DATE_TIME -> DAY_AND_TIME.format((LocalDateTime) value);
            case MONEY -> number(value, 2, 2);
            case QUANTITY -> number(value, 0, 3);
            case PERCENT -> number(value, 1, 1) + "%";
        };
    }

    private static String number(Object value, int minimum, int maximum) {
        NumberFormat format = NumberFormat.getNumberInstance(BRAZIL);
        format.setMinimumFractionDigits(minimum);
        format.setMaximumFractionDigits(maximum);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(value);
    }
}
