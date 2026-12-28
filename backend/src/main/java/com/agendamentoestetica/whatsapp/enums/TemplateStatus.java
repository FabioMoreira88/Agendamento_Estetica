package com.agendamentoestetica.whatsapp.enums;

public enum TemplateStatus {
    NOT_SENT,
    IN_REVIEW,
    APPROVED,
    REJECTED,
    /** A Meta parou de enviar este texto, em geral porque clientes o marcaram como indesejado. */
    PAUSED
}
