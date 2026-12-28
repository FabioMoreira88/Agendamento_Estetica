package com.agendamentoestetica.whatsapp;

import java.util.List;
import java.util.UUID;

/**
 * @param id volta nos avisos de entrega desta mensagem
 * @param to número com o código do país, só com dígitos
 * @param template nome do texto aprovado
 * @param values o que entra em cada lacuna, na ordem
 */
public record TemplateMessage(UUID id, String to, String template, List<String> values) {

    @Override
    public String toString() {
        return "TemplateMessage[id=" + id + ", template=" + template + "]";
    }
}
