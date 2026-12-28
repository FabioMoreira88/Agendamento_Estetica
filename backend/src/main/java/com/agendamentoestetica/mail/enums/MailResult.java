package com.agendamentoestetica.mail.enums;

public enum MailResult {
    SENT,
    /** O endereço não existe ou não recebe mensagens. Tentar de novo não adianta. */
    ADDRESS_REJECTED,
    /** O serviço de envio recusou o usuário e a senha configurados. */
    NOT_AUTHENTICATED,
    UNAVAILABLE
}
