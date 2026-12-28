package com.agendamentoestetica.mail;

import java.util.UUID;

/**
 * @param id o mesmo em todas as tentativas, para que quem recebe reconheça uma repetição
 * @param senderName nome que aparece como remetente
 */
public record Mail(UUID id, String senderName, String to, String subject, String text) {

    /** O texto pode ter um código de acesso, então não vai para logs. */
    @Override
    public String toString() {
        return "Mail";
    }
}
