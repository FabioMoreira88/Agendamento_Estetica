package com.agendamentoestetica.stock.enums;

public enum StockOperationKind {
    ENTRY,
    /** Usado em um atendimento concluído. */
    CONSUMPTION,
    INTERNAL_USE,
    LOSS,
    /** Devolvido ao fornecedor. */
    RETURN,
    COUNT,
    /** Desfaz uma entrada registrada por engano. */
    REVERSAL
}
