package com.agendamentoestetica.finance.enums;

public enum ExpenseKind {
    /** Não depende da quantidade de atendimentos, como o aluguel. */
    FIXED,
    /** Cresce com os atendimentos, como os produtos. */
    VARIABLE
}
