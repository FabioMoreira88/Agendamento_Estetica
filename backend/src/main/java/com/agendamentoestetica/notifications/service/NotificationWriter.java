package com.agendamentoestetica.notifications.service;

import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.notifications.channel.NotificationChannel;
import com.agendamentoestetica.notifications.dto.NewNotification;
import com.agendamentoestetica.notifications.entity.NotificationSetting;
import com.agendamentoestetica.notifications.enums.Channel;
import com.agendamentoestetica.notifications.enums.DeliveryStatus;
import com.agendamentoestetica.notifications.enums.NotificationType;
import com.agendamentoestetica.notifications.enums.SkipReason;
import com.agendamentoestetica.notifications.repository.NotificationDeliveryRepository;
import com.agendamentoestetica.notifications.repository.NotificationSettingRepository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Grava os avisos na transação do que os causou. O envio acontece depois, em {@link DeliveryDispatcher}. */
@Service
public class NotificationWriter {

    private final NotificationSettingRepository settings;
    private final NotificationDeliveryRepository deliveries;
    private final List<NotificationChannel> channels;
    private final ClientDirectory clients;
    private final JdbcClient jdbc;

    public NotificationWriter(
            NotificationSettingRepository settings,
            NotificationDeliveryRepository deliveries,
            List<NotificationChannel> channels,
            ClientDirectory clients,
            JdbcClient jdbc) {
        this.settings = settings;
        this.deliveries = deliveries;
        this.channels = channels.stream()
                .sorted(Comparator.comparing(NotificationChannel::channel))
                .toList();
        this.clients = clients;
        this.jdbc = jdbc;
    }

    /** Não faz nada quando a unidade desligou este aviso, o cliente está desativado ou o aviso já existe. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void write(NewNotification notification) {
        NotificationSetting setting = settings.findById(notification.unitId())
                .orElseGet(() -> new NotificationSetting(notification.unitId()));
        ClientSummary client = clients.findByIds(List.of(notification.clientId())).stream()
                .filter(ClientSummary::active)
                .findFirst()
                .orElse(null);
        if (client == null || !setting.sends(notification.type())) {
            return;
        }
        UUID id = UUID.randomUUID();
        Timestamp now = Timestamp.from(Instant.now());
        // Uma repetição não pode falhar, porque desfaria também o agendamento ou o pagamento que a causou.
        int written = jdbc.sql("""
                        INSERT INTO notification (id, unit_id, client_id, type, subject_id, unique_key, title, body,
                            text, text_values, valid_until, created_at)
                        VALUES (:id, :unitId, :clientId, :type, :subjectId, :uniqueKey, :title, :body,
                            :text, CAST(:textValues AS text[]), CAST(:validUntil AS timestamptz), :now)
                        ON CONFLICT (unique_key) DO NOTHING""")
                .param("id", id)
                .param("unitId", notification.unitId())
                .param("clientId", notification.clientId())
                .param("type", notification.type().name())
                .param("subjectId", notification.subjectId())
                .param("uniqueKey", notification.uniqueKey())
                .param("title", notification.text().title())
                .param("body", notification.text().body(notification.values()))
                .param("text", notification.text().name())
                .param("textValues", notification.values().toArray(String[]::new))
                .param(
                        "validUntil",
                        notification.validUntil() == null ? null : Timestamp.from(notification.validUntil()))
                .param("now", now)
                .update();
        if (written == 0) {
            return;
        }
        boolean taken = false;
        for (NotificationChannel channel : channelsFor(setting)) {
            SkipReason skipReason = skipReason(channel, setting, client);
            if (skipReason == null && taken) {
                skipReason = SkipReason.OTHER_CHANNEL;
            }
            taken |= skipReason == null;
            insertDelivery(id, channel.channel(), skipReason, now);
        }
    }

    private void insertDelivery(UUID notificationId, Channel channel, SkipReason skipReason, Timestamp now) {
        boolean skipped = skipReason != null;
        jdbc.sql("""
                        INSERT INTO notification_delivery (id, notification_id, channel, status, skip_reason,
                            tries, next_try_at, finished_at)
                        VALUES (:id, :notificationId, :channel, :status, :skipReason, 0,
                            CAST(:nextTryAt AS timestamptz), CAST(:finishedAt AS timestamptz))""")
                .param("id", UUID.randomUUID())
                .param("notificationId", notificationId)
                .param("channel", channel.name())
                .param("status", (skipped ? DeliveryStatus.SKIPPED : DeliveryStatus.PENDING).name())
                .param("skipReason", skipped ? skipReason.name() : null)
                .param("nextTryAt", skipped ? null : now)
                .param("finishedAt", skipped ? now : null)
                .update();
    }

    /** Desiste do que ainda não saiu sobre um assunto, porque já não vale. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void supersede(UUID subjectId, Set<NotificationType> types) {
        Instant now = Instant.now();
        deliveries
                .findOpenForChange(subjectId, types)
                .forEach(delivery -> delivery.skip(SkipReason.SUPERSEDED, now));
    }

    /** Os ligados na unidade. Com todos desligados fica o último, para o histórico mostrar por que nada saiu. */
    private List<NotificationChannel> channelsFor(NotificationSetting setting) {
        List<NotificationChannel> enabled = channels.stream()
                .filter(channel -> setting.isEnabled(channel.channel()))
                .toList();
        return enabled.isEmpty() ? List.of(channels.getLast()) : enabled;
    }

    private static SkipReason skipReason(
            NotificationChannel channel, NotificationSetting setting, ClientSummary client) {
        if (!setting.isEnabled(channel.channel()) || !channel.isConfigured()) {
            return SkipReason.CHANNEL_OFF;
        }
        return channel.addressOf(client).isEmpty() ? SkipReason.NO_ADDRESS : null;
    }
}
