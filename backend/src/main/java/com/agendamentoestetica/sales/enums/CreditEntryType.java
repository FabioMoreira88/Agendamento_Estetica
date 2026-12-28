package com.agendamentoestetica.sales.enums;

public enum CreditEntryType {
    /** Sinal que não foi usado no atendimento. */
    DEPOSIT,
    /** Estorno de um pagamento feito com sinal ou crédito. */
    SALE_REFUND,
    SALE_PAYMENT,
    /** Dinheiro devolvido ao cliente. */
    PAYOUT
}
