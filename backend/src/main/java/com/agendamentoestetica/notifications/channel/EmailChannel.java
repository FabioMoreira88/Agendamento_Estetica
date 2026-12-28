package com.agendamentoestetica.notifications.channel;

import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.mail.Mail;
import com.agendamentoestetica.mail.Mailer;
import com.agendamentoestetica.notifications.dto.OutgoingMessage;
import com.agendamentoestetica.notifications.enums.AttemptResult;
import com.agendamentoestetica.notifications.enums.Channel;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class EmailChannel implements NotificationChannel {

    private final Mailer mailer;

    public EmailChannel(Mailer mailer) {
        this.mailer = mailer;
    }

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }

    @Override
    public boolean isConfigured() {
        return mailer.isConfigured();
    }

    @Override
    public Optional<String> addressOf(ClientSummary client) {
        return Optional.ofNullable(client.email());
    }

    @Override
    public AttemptResult send(String address, OutgoingMessage message) {
        String text = """
                Olá, %s.

                %s

                Este aviso é automático. Se precisar mudar alguma coisa, fale com a unidade.
                """.formatted(message.clientName(), message.body());
        return switch (mailer.send(new Mail(message.id(), message.senderName(), address, message.title(), text))) {
            case SENT -> AttemptResult.SENT;
            case ADDRESS_REJECTED -> AttemptResult.ADDRESS_REJECTED;
            case NOT_AUTHENTICATED -> AttemptResult.NOT_AUTHENTICATED;
            case UNAVAILABLE -> AttemptResult.UNAVAILABLE;
        };
    }
}
