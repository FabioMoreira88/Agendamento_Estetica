package com.agendamentoestetica.notifications.listener;

import com.agendamentoestetica.notifications.channel.AppChannel;
import com.agendamentoestetica.notifications.service.DeliveryQueue;
import com.agendamentoestetica.push.PushFailed;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Quando a Apple ou o Google recusam um aviso já aceito, o próximo canal assume. */
@Component
public class PushListener {

    private final DeliveryQueue queue;

    public PushListener(DeliveryQueue queue) {
        this.queue = queue;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(PushFailed failed) {
        queue.reject(failed.id(), AppChannel.toAttempt(failed.result()));
    }
}
