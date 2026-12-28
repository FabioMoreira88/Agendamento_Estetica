package com.agendamentoestetica.health.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.health.dto.HealthRecordDtos;
import com.agendamentoestetica.health.entity.HealthRecord;
import com.agendamentoestetica.health.repository.HealthRecordRepository;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.scheduling.AttendedClients;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Toda leitura, alteração e exclusão fica na auditoria, sem nada do conteúdo. */
@Service
public class HealthRecordService {

    private static final String MANAGE = "health-record:manage";
    private static final String OWN = "health-record:own";

    private final HealthRecordRepository records;
    private final ClientDirectory clients;
    private final AttendedClients attended;
    private final UserDirectory users;
    private final AuditTrail audit;

    public HealthRecordService(
            HealthRecordRepository records,
            ClientDirectory clients,
            AttendedClients attended,
            UserDirectory users,
            AuditTrail audit) {
        this.records = records;
        this.clients = clients;
        this.attended = attended;
        this.users = users;
        this.audit = audit;
    }

    /** Não é só leitura, porque grava quem abriu a ficha. Se o registro falhar, ninguém vê o conteúdo. */
    @Transactional
    public HealthRecordDtos.Response open(UUID clientId) {
        ClientSummary client = require(clientId);
        List<HealthRecord> versions = records.findByClientIdOrderByVersionDesc(clientId);
        if (!versions.isEmpty() && clients.allowsHealthData(clientId)) {
            record("client.health_viewed", clientId);
        }
        return toResponse(client, versions);
    }

    @Transactional
    public HealthRecordDtos.Response save(UUID clientId, HealthRecordDtos.SaveRequest request) {
        ClientSummary client = require(clientId);
        if (!clients.allowsHealthData(clientId)) {
            throw ApiException.conflict("Registre antes o consentimento do cliente para guardar dados de saúde.");
        }
        List<HealthRecord> before = records.findByClientIdOrderByVersionDesc(clientId);
        int current = before.isEmpty() ? 0 : before.getFirst().getVersion();
        if (current != request.version()) {
            throw ApiException.staleVersion();
        }
        try {
            records.saveAndFlush(new HealthRecord(
                    clientId, current + 1, request, CurrentUser.id().orElseThrow()));
        } catch (DataIntegrityViolationException ex) {
            // Outra pessoa salvou a mesma versão ao mesmo tempo.
            throw ApiException.staleVersion();
        }
        record("client.health_saved", clientId);
        return toResponse(client, records.findByClientIdOrderByVersionDesc(clientId));
    }

    /** Funciona também sem consentimento, porque quem o retira costuma pedir a exclusão. */
    @Transactional
    public void erase(UUID clientId) {
        require(clientId);
        if (CurrentUser.requireScope(MANAGE).isEmpty() || records.eraseByClientId(clientId) == 0) {
            throw ApiException.notFound("Não há ficha de saúde para apagar.");
        }
        record("client.health_erased", clientId);
    }

    /** O cadastro é da empresa, então quem gerencia fichas alcança todas. O profissional, só as de quem atende. */
    private ClientSummary require(UUID clientId) {
        UnitScope own = CurrentUser.scopeOf(OWN);
        boolean manages = !CurrentUser.scopeOf(MANAGE).isEmpty();
        if (!manages && own.isEmpty()) {
            throw new AccessDeniedException(OWN);
        }
        boolean allowed = manages
                || CurrentUser.id()
                        .map(userId -> attended.isAttendedBy(clientId, userId, own))
                        .orElse(false);
        return clients.findByIds(List.of(clientId)).stream()
                .filter(client -> allowed)
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Cliente não encontrado."));
    }

    private void record(String action, UUID clientId) {
        audit.record(new AuditEntry(action, "client", clientId, null, Map.of()));
    }

    private HealthRecordDtos.Response toResponse(ClientSummary client, List<HealthRecord> versions) {
        boolean consented = clients.allowsHealthData(client.id());
        List<HealthRecord> shown = consented ? versions : List.of();
        Map<UUID, String> names = users
                .findByIds(shown.stream().map(HealthRecord::getRecordedBy).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(UserSummary::id, UserSummary::name));
        return new HealthRecordDtos.Response(
                new HealthRecordDtos.ClientResponse(client.id(), client.name()),
                consented,
                shown.stream()
                        .map(record -> new HealthRecordDtos.VersionResponse(
                                record.getVersion(),
                                record.getAllergies(),
                                record.getMedications(),
                                record.getConditions(),
                                record.getProcedures(),
                                record.getPregnancy(),
                                record.getCareNotes(),
                                record.getRecordedAt(),
                                names.get(record.getRecordedBy())))
                        .toList(),
                !versions.isEmpty() && !CurrentUser.scopeOf(MANAGE).isEmpty());
    }
}
