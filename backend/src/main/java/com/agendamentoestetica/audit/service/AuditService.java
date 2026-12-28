package com.agendamentoestetica.audit.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.audit.dto.AuditLogResponse;
import com.agendamentoestetica.audit.entity.AuditLog;
import com.agendamentoestetica.audit.repository.AuditLogRepository;
import com.agendamentoestetica.audit.specification.AuditLogFilter;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService implements AuditTrail {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "occurredAt", "id");

    private static final String USER = "user";

    private final AuditLogRepository logs;
    private final List<EntityNames> entityNames;

    public AuditService(AuditLogRepository logs, List<EntityNames> entityNames) {
        this.logs = logs;
        this.entityNames = entityNames;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditEntry entry) {
        recordAs(CurrentUser.id().orElse(null), entry);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordAs(UUID actorId, AuditEntry entry) {
        logs.save(new AuditLog(Instant.now().truncatedTo(ChronoUnit.MICROS), actorId, entry));
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> search(AuditLogFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope("audit:read");
        Page<AuditLog> found =
                logs.findAll(filter.toSpecification(scope), PageRequest.of(page, size, NEWEST_FIRST));
        Map<String, Map<UUID, String>> names = findNames(found.getContent());
        return PageResponse.of(
                found,
                log -> log.toResponse(
                        nameOf(names, USER, log.getActorId()), nameOf(names, log.getEntityType(), log.getEntityId())));
    }

    /** Uma consulta por tipo de registro, e não uma por linha. */
    private Map<String, Map<UUID, String>> findNames(List<AuditLog> page) {
        Map<String, Set<UUID>> ids = new HashMap<>();
        for (AuditLog log : page) {
            addId(ids, USER, log.getActorId());
            addId(ids, log.getEntityType(), log.getEntityId());
        }
        return entityNames.stream()
                .filter(source -> ids.containsKey(source.entityType()))
                .collect(Collectors.toMap(
                        EntityNames::entityType, source -> source.findNames(ids.get(source.entityType()))));
    }

    private static void addId(Map<String, Set<UUID>> ids, String type, UUID id) {
        if (id != null) {
            ids.computeIfAbsent(type, key -> new HashSet<>()).add(id);
        }
    }

    private static String nameOf(Map<String, Map<UUID, String>> names, String type, UUID id) {
        return id == null ? null : names.getOrDefault(type, Map.of()).get(id);
    }
}
