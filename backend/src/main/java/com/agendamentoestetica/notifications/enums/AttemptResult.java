package com.agendamentoestetica.notifications.enums;

public enum AttemptResult {
    SENT,
    /** O endereço não existe ou não recebe mensagens. Tentar de novo não adianta. */
    ADDRESS_REJECTED,
    /** O serviço de envio recusou o usuário e a senha configurados. */
    NOT_AUTHENTICATED,
    UNAVAILABLE,
    /** O servidor parou durante o envio. Não se sabe se o aviso saiu, então ele não é repetido sozinho. */
    INTERRUPTED
}
