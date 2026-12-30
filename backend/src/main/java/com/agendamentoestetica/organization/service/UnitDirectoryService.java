package com.agendamentoestetica.organization.service;

import com.agendamentoestetica.organization.UnitContact;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.organization.entity.Unit;
import com.agendamentoestetica.organization.repository.UnitRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UnitDirectoryService implements UnitDirectory {

    private final UnitRepository units;

    public UnitDirectoryService(UnitRepository units) {
        this.units = units;
    }

    @Override
    public List<UnitSummary> findByIds(Collection<UUID> ids) {
        return ids.isEmpty()
                ? List.of()
                : units.findByIdInOrderByName(ids).stream()
                        .map(UnitDirectoryService::toSummary)
                        .toList();
    }

    @Override
    public List<UnitSummary> findAll() {
        return units.findAll(Sort.by("name")).stream()
                .map(UnitDirectoryService::toSummary)
                .toList();
    }

    @Override
    public List<UnitSummary> findActive() {
        return units.findByActiveTrueOrderByName().stream()
                .map(UnitDirectoryService::toSummary)
                .toList();
    }

    @Override
    public List<UnitContact> findContacts(Collection<UUID> ids) {
        return units.findAllById(ids).stream()
                .map(unit -> new UnitContact(unit.getId(), unit.getPhone(), unit.getAddress()))
                .toList();
    }

    private static UnitSummary toSummary(Unit unit) {
        return new UnitSummary(
                unit.getId(), unit.getName(), unit.getTimeZone(), unit.isActive(), unit.getColor());
    }
}
