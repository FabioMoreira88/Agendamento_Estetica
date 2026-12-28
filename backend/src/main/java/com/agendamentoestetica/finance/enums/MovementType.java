package com.agendamentoestetica.finance.enums;

import com.agendamentoestetica.sales.MoneyMoved;

/** Motivo de uma entrada ou saída de dinheiro. */
public enum MovementType {
    SALE_PAYMENT,
    SALE_REFUND,
    DEPOSIT,
    CREDIT_PAYOUT,
    /** Dinheiro colocado no caixa, como troco. */
    SUPPLY,
    /** Dinheiro retirado do caixa, a sangria. */
    WITHDRAWAL;

    public static MovementType of(MoneyMoved.Cause cause) {
        return switch (cause) {
            case SALE_PAYMENT -> SALE_PAYMENT;
            case SALE_REFUND -> SALE_REFUND;
            case DEPOSIT -> DEPOSIT;
            case CREDIT_PAYOUT -> CREDIT_PAYOUT;
        };
    }

    /** Se é feito por quem opera o caixa, e não por um pagamento ou devolução a um cliente. */
    public boolean isManual() {
        return this == SUPPLY || this == WITHDRAWAL;
    }
}
