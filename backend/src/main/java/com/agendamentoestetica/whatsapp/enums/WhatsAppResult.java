package com.agendamentoestetica.whatsapp.enums;

public enum WhatsAppResult {
    /** A Meta aceitou a mensagem. Se ela chegou ou não, só o webhook diz. */
    ACCEPTED,
    /** O número não tem WhatsApp ou não pode receber. Tentar de novo não adianta. */
    NUMBER_REJECTED,
    /** A Meta recusou a conta da empresa: acesso vencido, número não registrado ou problema no pagamento. */
    ACCOUNT_REFUSED,
    /** O texto ainda não foi aprovado, ou foi pausado. */
    TEXT_NOT_APPROVED,
    UNAVAILABLE,
    /** A resposta se perdeu. Não se sabe se a mensagem saiu. */
    UNKNOWN;

    /**
     * Os códigos estão na página "WhatsApp error codes" da documentação da Meta.
     */
    public static WhatsAppResult ofErrorCode(int code) {
        return switch (code) {
            case 131026, 131030 -> NUMBER_REJECTED;
            case 0, 10, 190, 131005, 131031, 131042, 131045, 133010 -> ACCOUNT_REFUSED;
            case 132000, 132001, 132005, 132007, 132012, 132015, 132016 -> TEXT_NOT_APPROVED;
            default -> code >= 200 && code <= 299 ? ACCOUNT_REFUSED : UNAVAILABLE;
        };
    }
}
