package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.finance.entity.CashSession;
import com.agendamentoestetica.finance.repository.CashSessionRepository;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Na auditoria, o caixa aparece com o nome da unidade. */
@Component
public class CashNames implements EntityNames {

    private final CashSessionRepository sessions;
    private final UnitDirectory units;

    public CashNames(CashSessionRepository sessions, UnitDirectory units) {
        this.sessions = sessions;
        this.units = units;
    }

    @Override
    public String entityType() {
        return CashService.ENTITY_TYPE;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        List<CashSession> found = sessions.findAllById(ids);
        Map<UUID, String> names =
                units.findByIds(found.stream().map(CashSession::getUnitId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UnitSummary::id, UnitSummary::name));
        return found.stream().collect(Collectors.toMap(CashSession::getId, session -> names.get(session.getUnitId())));
    }
}
