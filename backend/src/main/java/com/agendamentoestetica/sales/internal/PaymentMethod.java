package com.agendamentoestetica.sales.internal;

enum PaymentMethod {
    CASH,
    PIX,
    DEBIT_CARD,
    CREDIT_CARD,
    BANK_TRANSFER,
    PAYMENT_LINK;

    boolean allowsInstallments() {
        return this == CREDIT_CARD;
    }
}
