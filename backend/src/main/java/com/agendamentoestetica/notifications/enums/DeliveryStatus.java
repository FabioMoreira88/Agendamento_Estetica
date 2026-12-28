package com.agendamentoestetica.notifications.enums;

public enum DeliveryStatus {
    PENDING,
    /** Entregue ao canal neste momento. */
    SENDING,
    SENT,
    FAILED,
    /** Não chegou a ser enviado. O motivo fica em {@link SkipReason}. */
    SKIPPED
}
