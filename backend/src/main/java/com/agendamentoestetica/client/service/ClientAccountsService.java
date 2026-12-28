package com.agendamentoestetica.client.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.client.ClientRecords;
import com.agendamentoestetica.client.dto.ClientAccountDtos;
import com.agendamentoestetica.client.dto.ClientDetails;
import com.agendamentoestetica.client.entity.Client;
import com.agendamentoestetica.client.entity.ClientAccount;
import com.agendamentoestetica.client.mapper.ClientMapper;
import com.agendamentoestetica.client.repository.ClientAccountRepository;
import com.agendamentoestetica.client.repository.ClientAccountRepository.Match;
import com.agendamentoestetica.client.repository.ClientRepository;
import com.agendamentoestetica.identity.ClientSignedUp;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Liga as contas do aplicativo aos cadastros. Uma conta nova começa em um cadastro novo, e só a equipe a liga ao que já
 * existia: saber o telefone de alguém não pode bastar para ver o histórico dessa pessoa.
 */
@Service
public class ClientAccountsService {

    private static final int MOST_MATCHES = 100;

    private final ClientAccountRepository accounts;
    private final ClientRepository clients;
    private final List<ClientRecords> records;
    private final AuditTrail audit;

    public ClientAccountsService(
            ClientAccountRepository accounts,
            ClientRepository clients,
            List<ClientRecords> records,
            AuditTrail audit) {
        this.accounts = accounts;
        this.clients = clients;
        this.records = records;
        this.audit = audit;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void open(ClientSignedUp signUp) {
        Client client = clients.saveAndFlush(new Client(new ClientDetails(
                signUp.name(), null, signUp.phone(), null, signUp.email(), null, null, null, null, false)));
        accounts.save(new ClientAccount(client.getId(), signUp.userId(), null));
        audit.recordAs(signUp.userId(), new AuditEntry("client.created", "client", client.getId(), null, Map.of()));
    }

    /** O que nunca foi usado é apagado. O resto fica marcado, porque há registros que a lei manda guardar. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void close(UUID userId) {
        List<ClientAccount> linked = accounts.findByUserForChange(userId);
        for (ClientAccount account : linked) {
            Client client = clients.findById(account.getClientId()).orElseThrow();
            boolean used = account.getLinkedBy() != null
                    || records.stream().anyMatch(source -> source.has(client.getId()));
            if (used) {
                client.requestDeletion();
            } else {
                client.erase();
            }
            record(used ? "client.deletion_requested" : "client.erased", client.getId());
        }
        accounts.deleteAll(linked);
    }

    @Transactional(readOnly = true)
    public List<ClientAccountDtos.MatchResponse> matches() {
        CurrentUser.requireScope(ClientService.MANAGE);
        List<Match> found = accounts.findMatches(MOST_MATCHES);
        Map<UUID, Client> byId = byId(found.stream()
                .flatMap(match -> Stream.of(match.getAccountClientId(), match.getClientId()))
                .distinct()
                .toList());
        return found.stream()
                .map(match -> new ClientAccountDtos.MatchResponse(
                        match.getUserId(),
                        ClientMapper.toSummary(byId.get(match.getAccountClientId())),
                        ClientMapper.toSummary(byId.get(match.getClientId())),
                        match.getSameEmail(),
                        match.getSamePhone()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ClientAccountDtos.StatusResponse status(UUID clientId) {
        CurrentUser.requireScope(ClientService.READ);
        if (!clients.existsById(clientId)) {
            throw clientNotFound();
        }
        return accounts.findById(clientId)
                .map(account -> toStatus(account.getUserId()))
                .orElse(new ClientAccountDtos.StatusResponse(null, List.of()));
    }

    /** O cadastro antigo passa a receber os próximos agendamentos, porque é nele que estão os pacotes e o crédito. */
    @Transactional
    public ClientAccountDtos.StatusResponse link(UUID userId, UUID clientId) {
        List<ClientAccount> linked = requireAccount(userId);
        Client client = clients.findById(clientId).filter(Client::isActive).orElseThrow(() ->
                ApiException.invalid("Escolha um cliente ativo."));
        if (accounts.existsById(clientId)) {
            throw ApiException.conflict("Este cadastro já está ligado a uma conta.");
        }
        if (linked.size() > 1) {
            throw ApiException.conflict("Esta conta já foi ligada a um cadastro. Desligue o outro antes.");
        }
        linked.forEach(account -> account.setMain(false));
        accounts.flush();
        accounts.saveAndFlush(
                new ClientAccount(client.getId(), userId, CurrentUser.id().orElseThrow()));
        record("client.account_linked", clientId);
        return toStatus(userId);
    }

    @Transactional
    public ClientAccountDtos.StatusResponse unlink(UUID userId, UUID clientId) {
        List<ClientAccount> linked = requireAccount(userId);
        ClientAccount removed = linked.stream()
                .filter(account -> account.getClientId().equals(clientId))
                .findFirst()
                .orElseThrow(ClientAccountsService::clientNotFound);
        if (removed.getLinkedBy() == null) {
            throw ApiException.conflict("Este cadastro foi criado com a conta e não pode ser desligado dela.");
        }
        accounts.delete(removed);
        accounts.flush();
        linked.stream().filter(account -> account != removed).forEach(account -> account.setMain(true));
        accounts.flush();
        record("client.account_unlinked", clientId);
        return toStatus(userId);
    }

    @Transactional
    public void reject(UUID userId, UUID clientId) {
        requireAccount(userId);
        if (!clients.existsById(clientId)) {
            throw clientNotFound();
        }
        accounts.reject(userId, clientId, CurrentUser.id().orElseThrow());
    }

    private List<ClientAccount> requireAccount(UUID userId) {
        CurrentUser.requireScope(ClientService.MANAGE);
        List<ClientAccount> linked = accounts.findByUserForChange(userId);
        if (linked.isEmpty()) {
            throw ApiException.notFound("Conta não encontrada.");
        }
        return linked;
    }

    private ClientAccountDtos.StatusResponse toStatus(UUID userId) {
        List<ClientAccount> linked = accounts.findByUserIdOrderByLinkedAtAsc(userId);
        Map<UUID, Client> byId =
                byId(linked.stream().map(ClientAccount::getClientId).toList());
        return new ClientAccountDtos.StatusResponse(
                userId,
                linked.stream()
                        .map(account -> new ClientAccountDtos.RecordResponse(
                                account.getClientId(),
                                byId.get(account.getClientId()).getName(),
                                account.isMain(),
                                account.getLinkedBy() != null,
                                account.getLinkedAt()))
                        .toList());
    }

    private Map<UUID, Client> byId(List<UUID> ids) {
        return clients.findAllById(ids).stream().collect(Collectors.toMap(Client::getId, Function.identity()));
    }

    private void record(String action, UUID clientId) {
        audit.record(new AuditEntry(action, "client", clientId, null, Map.of()));
    }

    private static ApiException clientNotFound() {
        return ApiException.notFound("Cliente não encontrado.");
    }
}
