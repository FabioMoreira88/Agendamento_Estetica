package com.agendamentoestetica.commission.enums;

/** De onde veio a regra aplicada, da que tem mais prioridade para a que tem menos. */
public enum CommissionSource {
    CAMPAIGN,
    PROFESSIONAL_SERVICE,
    PROFESSIONAL,
    /** Cadastrada no próprio serviço. */
    SERVICE,
    CATEGORY
}
