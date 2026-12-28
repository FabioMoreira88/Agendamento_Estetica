package com.agendamentoestetica.client.service;

import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.client.dto.ClientDetails;
import com.agendamentoestetica.client.entity.Client;
import com.agendamentoestetica.client.entity.ClientAccount;
import com.agendamentoestetica.client.enums.ConsentType;
import com.agendamentoestetica.client.repository.ClientAccountRepository;
import com.agendamentoestetica.client.repository.ClientConsentRepository;
import com.agendamentoestetica.client.repository.ClientRepository;
import com.agendamentoestetica.client.validation.Digits;
import com.agendamentoestetica.shared.TextSearch;
import com.agendamentoestetica.shared.dto.PageResponse;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ClientDirectoryService implements ClientDirectory {

    private final ClientRepository clients;
    private final ClientConsentRepository consents;
    private final ClientAccountRepository accounts;

    public ClientDirectoryService(
            ClientRepository clients, ClientConsentRepository consents, ClientAccountRepository accounts) {
        this.clients = clients;
        this.consents = consents;
        this.accounts = accounts;
    }

    @Override
    public List<ClientSummary> findByIds(Collection<UUID> ids) {
        return clients.findAllById(ids).stream()
                .map(ClientDirectoryService::toSummary)
                .toList();
    }

    @Override
    public PageResponse<ClientSummary> searchByName(Collection<UUID> ids, String name, int page, int size) {
        return PageResponse.of(
                clients.findAll(
                        (client, query, cb) -> cb.and(
                                client.get("id").in(ids),
                                name == null ? cb.conjunction() : TextSearch.contains(cb, client.get("name"), name)),
                        PageRequest.of(page, size, Sort.by("name", "id"))),
                ClientDirectoryService::toSummary);
    }

    @Override
    public Optional<AccountClients> findByAccount(UUID userId) {
        List<ClientAccount> linked = accounts.findByUserIdOrderByLinkedAtAsc(userId);
        return linked.stream()
                .filter(ClientAccount::isMain)
                .findFirst()
                .map(main -> new AccountClients(
                        main.getClientId(),
                        linked.stream().map(ClientAccount::getClientId).collect(Collectors.toSet())));
    }

    @Override
    public Optional<UUID> findAccount(UUID clientId) {
        return accounts.findById(clientId).map(ClientAccount::getUserId);
    }

    @Override
    public boolean allowsHealthData(UUID clientId) {
        return consents.findByClientIdAndTypeAndRevokedAtIsNull(clientId, ConsentType.HEALTH_DATA)
                .isPresent();
    }

    private static String noticesNumber(ClientDetails details) {
        String phone = details.whatsapp() == null ? details.phone() : details.whatsapp();
        return details.whatsappNotices() && phone != null ? Digits.international(phone) : null;
    }

    private static ClientSummary toSummary(Client client) {
        ClientDetails details = client.getDetails();
        return new ClientSummary(
                client.getId(),
                details.name(),
                details.phone() == null ? details.whatsapp() : details.phone(),
                details.email(),
                noticesNumber(details),
                details.preferences(),
                details.notes(),
                client.isActive());
    }
}
