package com.agendamentoestetica.sales.enums;

public enum DepositStatus {
    /** Guardado até a chegada do cliente. */
    HELD,
    /** Entrou como pagamento na conta. */
    APPLIED,
    /** Virou crédito do cliente. */
    CREDITED,
    /** Ficou com o estabelecimento, por falta ou cancelamento fora do prazo. */
    KEPT
}
