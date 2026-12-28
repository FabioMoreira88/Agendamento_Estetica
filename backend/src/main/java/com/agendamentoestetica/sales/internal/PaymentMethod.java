package com.agendamentoestetica.sales.internal;

enum PaymentMethod {
    CASH,
    PIX,
    DEBIT_CARD,
    CREDIT_CARD,
    BANK_TRANSFER,
    PAYMENT_LINK,
    /** Sinal recebido antes do atendimento. Só o sistema registra, na chegada do cliente. */
    DEPOSIT,
    /** Saldo que o cliente já tinha no estabelecimento. */
    CLIENT_CREDIT;

    boolean allowsInstallments() {
        return this == CREDIT_CARD;
    }

    /** Se o dinheiro entra ou sai agora. O sinal e o crédito já entraram antes. */
    boolean movesMoney() {
        return this != DEPOSIT && this != CLIENT_CREDIT;
    }
}
