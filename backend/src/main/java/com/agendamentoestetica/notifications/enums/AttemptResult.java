package com.agendamentoestetica.notifications.enums;

public enum AttemptResult {
    SENT,
    /** O endereço não existe ou não recebe mensagens. Tentar de novo não adianta. */
    ADDRESS_REJECTED,
    /** O serviço de envio recusou o usuário e a senha configurados. */
    NOT_AUTHENTICATED,
    /** O serviço recusou a conta da empresa: acesso vencido, número não registrado ou problema no pagamento. */
    ACCOUNT_REFUSED,
    /** A Meta ainda não aprovou o texto, ou o pausou. */
    TEXT_NOT_APPROVED,
    UNAVAILABLE,
    /**
     * O servidor parou ou a resposta se perdeu durante o envio. Não se sabe se o aviso saiu, então ele não é repetido
     * sozinho.
     */
    INTERRUPTED
}
