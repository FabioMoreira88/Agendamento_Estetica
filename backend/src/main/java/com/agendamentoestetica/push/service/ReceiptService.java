package com.agendamentoestetica.push.service;

import com.agendamentoestetica.push.PushFailed;
import com.agendamentoestetica.push.entity.PushTicket;
import com.agendamentoestetica.push.enums.PushResult;
import com.agendamentoestetica.push.repository.PushDeviceRepository;
import com.agendamentoestetica.push.repository.PushTicketRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Aceitar um aviso não garante que ele chegue: a Apple ou o Google podem recusar depois. */
@Service
public class ReceiptService {

    /** O tempo que o Expo recomenda esperar antes de perguntar. */
    private static final Duration WAIT = Duration.ofMinutes(15);

    /** O Expo apaga as respostas depois disso. */
    private static final Duration KEPT = Duration.ofHours(24);

    private static final int MOST_PER_REQUEST = 1000;

    private final ExpoClient expo;
    private final PushTicketRepository tickets;
    private final PushDeviceRepository devices;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    public ReceiptService(
            ExpoClient expo,
            PushTicketRepository tickets,
            PushDeviceRepository devices,
            ApplicationEventPublisher events,
            TransactionTemplate transaction) {
        this.expo = expo;
        this.tickets = tickets;
        this.devices = devices;
        this.events = events;
        this.transaction = transaction;
    }

    public void check(Instant now) {
        transaction.executeWithoutResult(status -> tickets.deleteOlderThan(now.minus(KEPT)));
        List<PushTicket> waiting = tickets.findBySentAtLessThanEqualOrderBySentAtAscIdAsc(
                now.minus(WAIT), Limit.of(MOST_PER_REQUEST));
        if (waiting.isEmpty() || !expo.isConfigured()) {
            return;
        }
        expo.findReceipts(waiting.stream().map(PushTicket::getId).toList())
                .ifPresent(receipts -> transaction.executeWithoutResult(status -> save(waiting, receipts)));
    }

    private void save(List<PushTicket> waiting, Map<String, PushResult> receipts) {
        Set<UUID> arrived = waiting.stream()
                .filter(ticket -> receipts.get(ticket.getId()) == PushResult.ACCEPTED)
                .map(PushTicket::getMessageId)
                .collect(Collectors.toSet());
        List<PushTicket> refused = waiting.stream()
                .filter(ticket -> receipts.containsKey(ticket.getId()))
                .filter(ticket -> receipts.get(ticket.getId()) != PushResult.ACCEPTED)
                .toList();
        List<String> gone = refused.stream()
                .filter(ticket -> receipts.get(ticket.getId()) == PushResult.NO_DEVICE)
                .map(PushTicket::getToken)
                .toList();
        if (!gone.isEmpty()) {
            devices.deleteByTokens(gone);
        }
        // Se um aparelho recebeu, a falha dos outros não importa.
        if (!arrived.isEmpty()) {
            tickets.deleteByMessages(arrived);
        }
        Map<UUID, PushResult> failures = new HashMap<>();
        refused.stream()
                .filter(ticket -> !arrived.contains(ticket.getMessageId()))
                .forEach(ticket -> failures.put(ticket.getMessageId(), receipts.get(ticket.getId())));
        if (!failures.isEmpty()) {
            tickets.deleteByIds(refused.stream().map(PushTicket::getId).toList());
        }
        failures.forEach((messageId, result) -> {
            if (!tickets.existsByMessageId(messageId)) {
                events.publishEvent(new PushFailed(messageId, result));
            }
        });
    }
}
