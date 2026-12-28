package com.agendamentoestetica.whatsapp;

/**
 * Alguém escreveu para o número dos avisos.
 *
 * @param from número com o código do país, só com dígitos
 */
public record ReplyReceived(String from, String text) {

    @Override
    public String toString() {
        return "ReplyReceived[***]";
    }
}
