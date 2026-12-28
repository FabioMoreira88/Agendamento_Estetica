package com.agendamentoestetica.client.internal;

import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ClientDirectoryService implements ClientDirectory {

    private final ClientRepository clients;
    private final ClientConsentRepository consents;

    ClientDirectoryService(ClientRepository clients, ClientConsentRepository consents) {
        this.clients = clients;
        this.consents = consents;
    }

    @Override
    public List<ClientSummary> findByIds(Collection<UUID> ids) {
        return clients.findAllById(ids).stream()
                .map(ClientDirectoryService::toSummary)
                .toList();
    }

    @Override
    public boolean allowsHealthData(UUID clientId) {
        return consents.findByClientIdAndTypeAndRevokedAtIsNull(clientId, ConsentType.HEALTH_DATA)
                .isPresent();
    }

    private static ClientSummary toSummary(Client client) {
        ClientDetails details = client.getDetails();
        return new ClientSummary(
                client.getId(),
                details.name(),
                details.phone() == null ? details.whatsapp() : details.phone(),
                details.preferences(),
                details.notes(),
                client.isActive());
    }
}
