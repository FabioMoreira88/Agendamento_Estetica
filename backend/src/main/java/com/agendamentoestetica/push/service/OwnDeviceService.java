package com.agendamentoestetica.push.service;

import com.agendamentoestetica.identity.SessionDirectory;
import com.agendamentoestetica.push.repository.PushDeviceRepository;
import com.agendamentoestetica.shared.CurrentUser;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** O celular de quem chama. Só clientes recebem avisos. */
@Service
public class OwnDeviceService {

    private final PushDeviceRepository devices;
    private final SessionDirectory sessions;

    public OwnDeviceService(PushDeviceRepository devices, SessionDirectory sessions) {
        this.devices = devices;
        this.sessions = sessions;
    }

    @Transactional
    public void register(String token) {
        UUID userId = CurrentUser.requireClient();
        UUID sessionId = sessions.requireCurrentId();
        devices.deleteFromOthers(token, sessionId);
        devices.put(sessionId, userId, token);
    }

    @Transactional
    public void remove() {
        CurrentUser.requireClient();
        devices.deleteBySession(sessions.requireCurrentId());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void forget(UUID userId) {
        devices.deleteByUser(userId);
    }
}
