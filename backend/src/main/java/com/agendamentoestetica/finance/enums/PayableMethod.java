package com.agendamentoestetica.finance.enums;

/** Como o estabelecimento paga uma despesa. */
public enum PayableMethod {
    PIX,
    /** Boleto. */
    BANK_SLIP,
    BANK_TRANSFER,
    /** Débito automático. */
    DIRECT_DEBIT,
    CASH,
    DEBIT_CARD,
    CREDIT_CARD
}
