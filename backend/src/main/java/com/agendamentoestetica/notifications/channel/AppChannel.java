package com.agendamentoestetica.notifications.channel;

import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.notifications.dto.OutgoingMessage;
import com.agendamentoestetica.notifications.enums.AttemptResult;
import com.agendamentoestetica.notifications.enums.Channel;
import com.agendamentoestetica.push.Push;
import com.agendamentoestetica.push.PushMessage;
import com.agendamentoestetica.push.enums.PushResult;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** O endereço é a conta do cliente, e o aviso vai para todos os celulares em que ela está aberta. */
@Component
public class AppChannel implements NotificationChannel {

    private final Push push;
    private final ClientDirectory clients;

    public AppChannel(Push push, ClientDirectory clients) {
        this.push = push;
        this.clients = clients;
    }

    @Override
    public Channel channel() {
        return Channel.APP;
    }

    @Override
    public boolean isConfigured() {
        return push.isConfigured();
    }

    @Override
    public Optional<String> addressOf(ClientSummary client) {
        return clients.findAccount(client.id()).filter(push::reaches).map(UUID::toString);
    }

    @Override
    public AttemptResult send(String address, OutgoingMessage message) {
        // O aplicativo usa o tipo e o assunto para abrir a tela certa.
        Map<String, String> data = Map.of(
                "type", message.type().name(),
                "subjectId", message.subjectId().toString());
        return toAttempt(push.send(new PushMessage(
                message.id(),
                UUID.fromString(address),
                message.title(),
                message.body(),
                data,
                message.validUntil())));
    }

    public static AttemptResult toAttempt(PushResult result) {
        return switch (result) {
            case ACCEPTED -> AttemptResult.SENT;
            case NO_DEVICE -> AttemptResult.ADDRESS_REJECTED;
            case NOT_AUTHENTICATED -> AttemptResult.NOT_AUTHENTICATED;
            case REFUSED -> AttemptResult.ACCOUNT_REFUSED;
            case UNAVAILABLE -> AttemptResult.UNAVAILABLE;
            case UNKNOWN -> AttemptResult.INTERRUPTED;
        };
    }
}
