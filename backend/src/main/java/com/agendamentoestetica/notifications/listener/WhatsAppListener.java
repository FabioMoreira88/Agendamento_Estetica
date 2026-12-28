package com.agendamentoestetica.notifications.listener;

import com.agendamentoestetica.client.ClientContacts;
import com.agendamentoestetica.notifications.channel.WhatsAppChannel;
import com.agendamentoestetica.notifications.service.DeliveryQueue;
import com.agendamentoestetica.whatsapp.MessageDelivered;
import com.agendamentoestetica.whatsapp.MessageFailed;
import com.agendamentoestetica.whatsapp.ReplyReceived;
import java.util.Locale;
import java.util.Set;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Completa o histórico com o que a Meta conta depois do envio. */
@Component
@Transactional(propagation = Propagation.MANDATORY)
public class WhatsAppListener {

    private static final Set<String> STOP = Set.of("SAIR", "PARAR", "PARE", "STOP");

    private final DeliveryQueue queue;
    private final ClientContacts contacts;

    public WhatsAppListener(DeliveryQueue queue, ClientContacts contacts) {
        this.queue = queue;
        this.contacts = contacts;
    }

    @EventListener
    public void on(MessageDelivered delivered) {
        queue.confirm(delivered.id());
    }

    @EventListener
    public void on(MessageFailed failed) {
        queue.reject(failed.id(), WhatsAppChannel.toAttempt(failed.result()));
    }

    /** Só a palavra sozinha vale. "Cancelar" fica de fora, porque costuma ser sobre o horário. */
    @EventListener
    public void on(ReplyReceived reply) {
        String word = reply.text().replaceAll("[^\\p{L}]", " ").strip().toUpperCase(Locale.ROOT);
        if (STOP.contains(word)) {
            contacts.refuseWhatsapp(reply.from());
        }
    }
}
