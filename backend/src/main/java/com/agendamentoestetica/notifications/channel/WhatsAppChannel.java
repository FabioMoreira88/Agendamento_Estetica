package com.agendamentoestetica.notifications.channel;

import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.notifications.dto.OutgoingMessage;
import com.agendamentoestetica.notifications.enums.AttemptResult;
import com.agendamentoestetica.notifications.enums.Channel;
import com.agendamentoestetica.whatsapp.TemplateMessage;
import com.agendamentoestetica.whatsapp.WhatsApp;
import com.agendamentoestetica.whatsapp.enums.WhatsAppResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class WhatsAppChannel implements NotificationChannel {

    private final WhatsApp whatsApp;

    public WhatsAppChannel(WhatsApp whatsApp) {
        this.whatsApp = whatsApp;
    }

    @Override
    public Channel channel() {
        return Channel.WHATSAPP;
    }

    @Override
    public boolean isConfigured() {
        return whatsApp.isConfigured();
    }

    @Override
    public Optional<String> addressOf(ClientSummary client) {
        return Optional.ofNullable(client.noticesNumber());
    }

    @Override
    public AttemptResult send(String address, OutgoingMessage message) {
        List<String> values = new ArrayList<>(message.values());
        values.addFirst(message.clientName());
        return toAttempt(whatsApp.send(
                new TemplateMessage(message.id(), address, message.text().template(), values)));
    }

    public static AttemptResult toAttempt(WhatsAppResult result) {
        return switch (result) {
            case ACCEPTED -> AttemptResult.SENT;
            case NUMBER_REJECTED -> AttemptResult.ADDRESS_REJECTED;
            case ACCOUNT_REFUSED -> AttemptResult.ACCOUNT_REFUSED;
            case TEXT_NOT_APPROVED -> AttemptResult.TEXT_NOT_APPROVED;
            case UNAVAILABLE -> AttemptResult.UNAVAILABLE;
            case UNKNOWN -> AttemptResult.INTERRUPTED;
        };
    }
}
