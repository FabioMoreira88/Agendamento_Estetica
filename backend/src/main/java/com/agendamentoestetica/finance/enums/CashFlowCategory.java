package com.agendamentoestetica.finance.enums;

/** De onde vem ou para onde vai o dinheiro. */
public enum CashFlowCategory {
    /** Dinheiro, Pix e transferência, que caem na hora. */
    RECEIPTS,
    /** Depósitos da operadora do cartão. */
    CARD_DEPOSITS,
    /** Estornos e créditos devolvidos aos clientes. */
    REFUNDS,
    EXPENSES,
    COMMISSIONS
}
