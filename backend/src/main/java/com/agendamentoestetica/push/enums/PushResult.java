package com.agendamentoestetica.push.enums;

public enum PushResult {
    /** O serviço aceitou para pelo menos um aparelho. Isso não quer dizer que a pessoa viu. */
    ACCEPTED,
    /** Nenhum aparelho da pessoa recebe mais avisos. */
    NO_DEVICE,
    /** O serviço recusou o acesso configurado no servidor. */
    NOT_AUTHENTICATED,
    /** O serviço, a Apple ou o Google recusaram o pedido. Repetir igual não adianta. */
    REFUSED,
    /** O serviço não respondeu ou pediu para esperar. O aviso não saiu. */
    UNAVAILABLE,
    /** A resposta se perdeu, e o aviso pode ter saído. */
    UNKNOWN
}
