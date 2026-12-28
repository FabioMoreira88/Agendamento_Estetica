package com.agendamentoestetica.push.service;

import com.agendamentoestetica.identity.SessionDirectory;
import com.agendamentoestetica.push.Push;
import com.agendamentoestetica.push.PushMessage;
import com.agendamentoestetica.push.entity.PushDevice;
import com.agendamentoestetica.push.entity.PushTicket;
import com.agendamentoestetica.push.enums.PushResult;
import com.agendamentoestetica.push.repository.PushDeviceRepository;
import com.agendamentoestetica.push.repository.PushTicketRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** O serviço do Expo repassa cada aviso à Apple ou ao Google. */
@Service
public class ExpoPush implements Push {

    private final ExpoClient expo;
    private final PushDeviceRepository devices;
    private final PushTicketRepository tickets;
    private final SessionDirectory sessions;
    private final TransactionTemplate transaction;

    public ExpoPush(
            ExpoClient expo,
            PushDeviceRepository devices,
            PushTicketRepository tickets,
            SessionDirectory sessions,
            TransactionTemplate transaction) {
        this.expo = expo;
        this.devices = devices;
        this.tickets = tickets;
        this.sessions = sessions;
        this.transaction = transaction;
    }

    @Override
    public boolean isConfigured() {
        return expo.isConfigured();
    }

    @Override
    public boolean reaches(UUID userId) {
        return !findTokens(userId).isEmpty();
    }

    @Override
    public PushResult send(PushMessage message) {
        if (!isConfigured()) {
            return PushResult.UNAVAILABLE;
        }
        List<String> tokens = findTokens(message.userId());
        if (tokens.isEmpty()) {
            return PushResult.NO_DEVICE;
        }
        ExpoClient.Answer answer = expo.send(message, tokens);
        if (answer.result() != PushResult.ACCEPTED) {
            return answer.result();
        }
        return save(message.id(), tokens, answer.tickets());
    }

    /** Basta um aparelho aceitar. Com todos recusando, vale o motivo que ainda pode passar. */
    private PushResult save(UUID messageId, List<String> tokens, List<ExpoClient.Ticket> answers) {
        Instant now = Instant.now();
        List<PushTicket> accepted = new ArrayList<>();
        List<String> gone = new ArrayList<>();
        Set<PushResult> refusals = EnumSet.noneOf(PushResult.class);
        for (int index = 0; index < tokens.size(); index++) {
            ExpoClient.Ticket ticket = answers.get(index);
            if (ticket.result() == PushResult.ACCEPTED) {
                accepted.add(new PushTicket(ticket.id(), messageId, tokens.get(index), now));
            } else {
                refusals.add(ticket.result());
            }
            if (ticket.result() == PushResult.NO_DEVICE) {
                gone.add(tokens.get(index));
            }
        }
        transaction.executeWithoutResult(status -> {
            if (!gone.isEmpty()) {
                devices.deleteByTokens(gone);
            }
            tickets.saveAll(accepted);
        });
        if (!accepted.isEmpty()) {
            return PushResult.ACCEPTED;
        }
        return refusals.contains(PushResult.UNAVAILABLE)
                ? PushResult.UNAVAILABLE
                : refusals.contains(PushResult.REFUSED) ? PushResult.REFUSED : PushResult.NO_DEVICE;
    }

    private List<String> findTokens(UUID userId) {
        List<PushDevice> found = devices.findByUserId(userId);
        Set<UUID> open =
                sessions.findNotEnded(found.stream().map(PushDevice::getSessionId).toList());
        return found.stream()
                .filter(device -> open.contains(device.getSessionId()))
                .map(PushDevice::getToken)
                .toList();
    }
}
