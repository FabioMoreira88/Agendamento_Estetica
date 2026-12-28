package com.agendamentoestetica.stock.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.stock.entity.StockOperation;
import com.agendamentoestetica.stock.repository.StockOperationRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Na auditoria, a ação aparece com o nome da unidade. */
@Component
public class StockOperationNames implements EntityNames {

    private final StockOperationRepository operations;
    private final UnitDirectory units;

    public StockOperationNames(StockOperationRepository operations, UnitDirectory units) {
        this.operations = operations;
        this.units = units;
    }

    @Override
    public String entityType() {
        return StockOperationService.ENTITY_TYPE;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        List<StockOperation> found = operations.findAllById(ids);
        Map<UUID, String> names = units
                .findByIds(found.stream().map(StockOperation::getUnitId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(UnitSummary::id, UnitSummary::name));
        return found.stream()
                .collect(Collectors.toMap(StockOperation::getId, operation -> names.get(operation.getUnitId())));
    }
}
