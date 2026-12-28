package com.agendamentoestetica.client.service;

import com.agendamentoestetica.audit.AuditChanges;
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
 * Liga as contas do aplicativo aos cadastros. O e-mail é a chave: quem confirma o e-mail de um cadastro passa a
 * usar esse cadastro. Pelo telefone, só a equipe liga, porque saber o de alguém não pode bastar para ver o histórico
 * dessa pessoa.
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
        Client known = clients.findByEmail(signUp.email()).orElse(null);
        if (known != null && !accounts.existsById(known.getId())) {
            adopt(known, signUp);
            return;
        }
        // Se o cadastro com este e-mail já é de outra conta, a equipe precisa resolver. Até lá, este fica sem e-mail.
        String email = known == null ? signUp.email() : null;
        Client client = clients.saveAndFlush(new Client(new ClientDetails(
                signUp.name(), null, signUp.phone(), null, email, null, null, null, null, false)));
        accounts.save(ClientAccount.first(client.getId(), signUp.userId(), false));
        audit.recordAs(signUp.userId(), new AuditEntry("client.created", "client", client.getId(), null, Map.of()));
    }

    private void adopt(Client client, ClientSignedUp signUp) {
        ClientDetails before = client.getDetails();
        client.adoptedBy(signUp.name(), signUp.phone(), signUp.email());
        accounts.save(ClientAccount.first(client.getId(), signUp.userId(), true));
        audit.recordAs(
                signUp.userId(),
                new AuditEntry(
                        "client.account_linked", "client", client.getId(), null, changes(before, client.getDetails())));
    }

    /** O que nunca foi usado é apagado. O resto fica marcado, porque há registros que a lei manda guardar. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void close(UUID userId) {
        List<ClientAccount> linked = accounts.findByUserForChange(userId);
        for (ClientAccount account : linked) {
            Client client = clients.findById(account.getClientId()).orElseThrow();
            boolean used = account.isAlreadyExisted()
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
                        ClientMapper.toSummary(byId.get(match.getClientId()))))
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

    /**
     * O cadastro antigo passa a receber os próximos agendamentos, porque é nele que estão os pacotes e o crédito. Ele
     * fica com os dados da conta, e o que foi criado com ela sai da lista de clientes.
     */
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
        ClientAccount first = linked.getFirst();
        first.setMain(false);
        Client own = clients.findById(first.getClientId()).orElseThrow();
        ClientDetails contact = own.getDetails();
        own.update(contact.withContact(contact.name(), contact.phone(), null));
        // O e-mail é único, então precisa sair de um cadastro antes de entrar no outro.
        clients.flush();
        ClientDetails before = client.getDetails();
        client.update(before.withContact(
                contact.name(),
                contact.phone() == null ? before.phone() : contact.phone(),
                contact.email() == null ? before.email() : contact.email()));
        accounts.saveAndFlush(
                ClientAccount.linked(clientId, userId, CurrentUser.id().orElseThrow()));
        audit.record(new AuditEntry(
                "client.account_linked", "client", clientId, null, changes(before, client.getDetails())));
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
            throw ApiException.conflict("Este é o primeiro cadastro da conta e não pode ser desligado dela.");
        }
        ClientAccount first = linked.stream()
                .filter(account -> account != removed)
                .findFirst()
                .orElseThrow();
        accounts.delete(removed);
        accounts.flush();
        returnEmail(clientId, first.getClientId());
        first.setMain(true);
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

    /** O e-mail é de quem usa a conta, então volta para o cadastro que fica com ela. */
    private void returnEmail(UUID fromId, UUID toId) {
        Client to = clients.findById(toId).orElseThrow();
        ClientDetails kept = to.getDetails();
        if (kept.email() != null) {
            return;
        }
        Client from = clients.findById(fromId).orElseThrow();
        ClientDetails removed = from.getDetails();
        from.update(removed.withContact(removed.name(), removed.phone(), null));
        clients.flush();
        to.update(kept.withContact(kept.name(), kept.phone(), removed.email()));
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

    private static Map<String, AuditEntry.Change> changes(ClientDetails before, ClientDetails after) {
        return AuditChanges.withoutValues(
                AuditChanges.between(ClientMapper.toAuditState(before), ClientMapper.toAuditState(after)));
    }

    private void record(String action, UUID clientId) {
        audit.record(new AuditEntry(action, "client", clientId, null, Map.of()));
    }

    private static ApiException clientNotFound() {
        return ApiException.notFound("Cliente não encontrado.");
    }
}
