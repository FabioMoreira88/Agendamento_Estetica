package com.agendamentoestetica.reports.enums;

/** Como o valor de uma coluna é lido, alinhado e formatado. */
public enum ReportColumnKind {
    TEXT,
    DATE,
    /** Data e hora no fuso da unidade. */
    DATE_TIME,
    MONEY,
    QUANTITY,
    PERCENT;

    public boolean isNumber() {
        return this == MONEY || this == QUANTITY || this == PERCENT;
    }
}
