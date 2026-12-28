package com.agendamentoestetica.organization.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.organization.entity.Unit;
import com.agendamentoestetica.organization.repository.UnitRepository;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class UnitNames implements EntityNames {

    private final UnitRepository units;

    public UnitNames(UnitRepository units) {
        this.units = units;
    }

    @Override
    public String entityType() {
        return "unit";
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return units.findAllById(ids).stream().collect(Collectors.toMap(Unit::getId, Unit::getName));
    }
}
