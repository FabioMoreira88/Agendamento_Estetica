package com.agendamentoestetica.notifications.service;

import com.agendamentoestetica.notifications.channel.NotificationChannel;
import com.agendamentoestetica.notifications.dto.OutgoingMessage;
import com.agendamentoestetica.notifications.entity.Notification;
import com.agendamentoestetica.notifications.enums.AttemptResult;
import com.agendamentoestetica.notifications.enums.Channel;
import com.agendamentoestetica.notifications.enums.SkipReason;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Envia o que está na fila. */
@Service
public class DeliveryDispatcher {

    private final DeliveryQueue queue;
    private final Map<Channel, NotificationChannel> channels;
    private final ClientDirectory clients;
    private final UnitDirectory units;

    public DeliveryDispatcher(
            DeliveryQueue queue, List<NotificationChannel> channels, ClientDirectory clients, UnitDirectory units) {
        this.queue = queue;
        this.channels =
                channels.stream().collect(Collectors.toMap(NotificationChannel::channel, Function.identity()));
        this.clients = clients;
        this.units = units;
    }

    /** @param limit quantos envios fazer, no máximo */
    public void dispatch(int limit) {
        queue.closeInterrupted(Instant.now());
        for (int sent = 0; sent < limit; sent++) {
            Optional<DeliveryQueue.Claimed> claimed = queue.claimNext(Instant.now());
            if (claimed.isEmpty()) {
                return;
            }
            send(claimed.get());
        }
    }

    private void send(DeliveryQueue.Claimed claimed) {
        UUID deliveryId = claimed.delivery().getId();
        Notification notification = claimed.notification();
        NotificationChannel channel = channels.get(claimed.delivery().getChannel());
        // O endereço é lido agora, e não quando o aviso foi criado, porque o cadastro pode ter sido corrigido.
        ClientSummary client = clients.findByIds(List.of(notification.getClientId())).getFirst();
        String address = client.active() ? channel.addressOf(client).orElse(null) : null;
        if (address == null) {
            queue.skip(deliveryId, SkipReason.NO_ADDRESS);
            return;
        }
        AttemptResult result = channel.send(
                address,
                new OutgoingMessage(
                        deliveryId,
                        units.findByIds(List.of(notification.getUnitId()))
                                .getFirst()
                                .name(),
                        client.name(),
                        notification.getType(),
                        notification.getSubjectId(),
                        notification.getValidUntil(),
                        notification.getTitle(),
                        notification.getBody(),
                        notification.getText(),
                        notification.getTextValues()));
        queue.finish(deliveryId, result);
    }
}
