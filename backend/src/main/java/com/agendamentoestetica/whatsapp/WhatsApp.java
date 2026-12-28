package com.agendamentoestetica.whatsapp;

import com.agendamentoestetica.whatsapp.enums.WhatsAppResult;
import java.util.Map;

public interface WhatsApp {

    /** Se o servidor tem o que precisa para enviar. */
    boolean isConfigured();

    /** Espera a resposta da Meta. Não lança exceção em falhas de envio. */
    WhatsAppResult send(TemplateMessage message);

    /** A situação dos textos que a conta da empresa já tem na Meta, pelo nome. */
    Map<String, TemplateReview> findReviews();

    /** Pede à Meta que conte a este sistema o que acontece com as mensagens. Pode ser repetido. */
    void subscribe();

    /** Manda um texto para a aprovação da Meta. */
    void submit(TemplateText text);
}
