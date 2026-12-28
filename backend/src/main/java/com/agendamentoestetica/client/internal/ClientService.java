package com.agendamentoestetica.client.internal;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.shared.ApiException;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.ErrorCode;
import com.agendamentoestetica.shared.PageResponse;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** O cadastro é único na empresa, então a permissão em qualquer unidade dá acesso a todos os clientes. */
@Service
class ClientService {

    static final String READ = "client:read";
    static final String MANAGE = "client:manage";

    private static final Sort BY_NAME = Sort.by("name", "id");

    private final ClientRepository clients;
    private final AuditTrail audit;

    ClientService(ClientRepository clients, AuditTrail audit) {
        this.clients = clients;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    PageResponse<ClientDtos.Summary> list(ClientFilter filter, int page, int size) {
        CurrentUser.requireScope(READ);
        return PageResponse.of(
                clients.findAll(filter.toSpecification(), PageRequest.of(page, size, BY_NAME)),
                ClientMapper::toSummary);
    }

    @Transactional(readOnly = true)
    ClientDtos.Response get(UUID id) {
        CurrentUser.requireScope(READ);
        return ClientMapper.toResponse(find(id));
    }

    @Transactional
    ClientDtos.Response create(ClientDtos.CreateRequest request) {
        CurrentUser.requireScope(MANAGE);
        ClientDetails details = new ClientDetails(
                request.name().strip(),
                cpfDigits(request.cpf()),
                optional(request.phone()),
                optional(request.whatsapp()),
                optional(request.email()),
                request.birthDate(),
                request.address(),
                optional(request.preferences()),
                optional(request.notes()));
        requireFreeCpf(details.cpf(), null);
        if (!request.allowDuplicatePhone()) {
            requireNewPhones(details, null);
        }
        Client client = clients.saveAndFlush(new Client(details));
        audit.record(new AuditEntry("client.created", "client", client.getId(), null, Map.of()));
        return ClientMapper.toResponse(client);
    }

    @Transactional
    ClientDtos.Response update(UUID id, ClientDtos.UpdateRequest request) {
        CurrentUser.requireScope(MANAGE);
        Client client = find(id);
        client.requireVersion(request.version());
        ClientDetails before = client.getDetails();
        ClientDetails after = new ClientDetails(
                request.name() == null ? before.name() : request.name().strip(),
                request.cpf() == null ? before.cpf() : cpfDigits(request.cpf()),
                edited(request.phone(), before.phone()),
                edited(request.whatsapp(), before.whatsapp()),
                edited(request.email(), before.email()),
                request.birthDate() == null ? before.birthDate() : parseBirthDate(request.birthDate()),
                request.address() == null ? before.address() : request.address(),
                edited(request.preferences(), before.preferences()),
                edited(request.notes(), before.notes()));
        requireFreeCpf(after.cpf(), id);
        boolean phonesChanged = !Objects.equals(before.phone(), after.phone())
                || !Objects.equals(before.whatsapp(), after.whatsapp());
        if (phonesChanged && !request.allowDuplicatePhone()) {
            requireNewPhones(after, id);
        }

        boolean wasActive = client.isActive();
        client.update(after);
        client.setActive(request.active() == null ? wasActive : request.active());
        clients.flush();

        Map<String, AuditEntry.Change> changes = AuditChanges.withoutValues(
                AuditChanges.between(ClientMapper.toAuditState(before), ClientMapper.toAuditState(after)));
        if (wasActive != client.isActive()) {
            changes.put("active", new AuditEntry.Change(wasActive, client.isActive()));
        }
        if (!changes.isEmpty()) {
            audit.record(new AuditEntry("client.updated", "client", id, null, changes));
        }
        return ClientMapper.toResponse(client);
    }

    Client find(UUID id) {
        return clients.findById(id).orElseThrow(() -> ApiException.notFound("Cliente não encontrado."));
    }

    private void requireFreeCpf(String cpf, UUID ownId) {
        if (cpf == null) {
            return;
        }
        clients.findByCpf(cpf).filter(other -> !other.getId().equals(ownId)).ifPresent(other -> {
            throw ApiException.conflict("Este CPF já é de " + other.getName() + ".");
        });
    }

    /** Só um aviso: pessoas da mesma família podem usar o mesmo telefone. */
    private void requireNewPhones(ClientDetails details, UUID ownId) {
        Stream.of(details.phone(), details.whatsapp())
                .filter(Objects::nonNull)
                .map(Digits::ofPhone)
                .distinct()
                .flatMap(digits -> clients.findByAnyPhone(digits).stream())
                .filter(other -> !other.getId().equals(ownId))
                .findFirst()
                .ifPresent(other -> {
                    throw new ApiException(
                            ErrorCode.DUPLICATE_PHONE, "Este telefone já é de " + other.getName() + ".");
                });
    }

    private static String cpfDigits(String cpf) {
        return cpf == null || cpf.isEmpty() ? null : Digits.only(cpf);
    }

    private static String edited(String requested, String current) {
        return requested == null ? current : optional(requested);
    }

    private static String optional(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    private static LocalDate parseBirthDate(String text) {
        if (text.isEmpty()) {
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(text);
            if (date.isBefore(LocalDate.now())) {
                return date;
            }
        } catch (DateTimeException e) {
            // Mesmo tratamento de uma data no futuro.
        }
        throw ApiException.invalid("A data de nascimento não é válida.");
    }
}
