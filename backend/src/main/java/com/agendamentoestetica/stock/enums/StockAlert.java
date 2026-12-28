package com.agendamentoestetica.stock.enums;

public enum StockAlert {
    /** Um atendimento usou mais do que havia registrado. */
    NEGATIVE,
    BELOW_MINIMUM,
    /** Há um lote vencido ou que vence nos próximos 30 dias. */
    EXPIRING
}
