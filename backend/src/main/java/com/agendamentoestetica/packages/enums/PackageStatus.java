package com.agendamentoestetica.packages.enums;

public enum PackageStatus {
    ACTIVE,
    /** Todas as sessões foram usadas. */
    FINISHED,
    /** Ainda tem sessões, mas a validade passou. */
    EXPIRED,
    CANCELLED
}
