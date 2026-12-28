package com.agendamentoestetica.commission.enums;

public enum CommissionStatus {
    /** Nenhuma regra valia no dia do atendimento. */
    NO_RULE,
    /** Há um valor a pagar, ou a descontar no próximo pagamento. */
    PAYABLE,
    /** O que falta depende de o cliente pagar. */
    WAITING_CLIENT,
    SETTLED
}
