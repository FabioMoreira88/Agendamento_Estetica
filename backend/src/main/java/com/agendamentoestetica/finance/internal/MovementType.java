package com.agendamentoestetica.finance.internal;


/** Motivo de uma entrada ou saída de dinheiro. */
enum MovementType {
    SALE_PAYMENT,
    SALE_REFUND,
    DEPOSIT,
    CREDIT_PAYOUT,
    /** Dinheiro colocado no caixa, como troco. */
    SUPPLY,
    /** Dinheiro retirado do caixa, a sangria. */
    WITHDRAWAL;

    /** Se é feito por quem opera o caixa, e não por um pagamento ou devolução a um cliente. */
    boolean isManual() {
        return this == SUPPLY || this == WITHDRAWAL;
    }
}
