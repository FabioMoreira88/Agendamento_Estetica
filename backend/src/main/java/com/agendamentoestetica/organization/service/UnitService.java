package com.agendamentoestetica.organization.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.organization.dto.UnitDtos;
import com.agendamentoestetica.organization.entity.Unit;
import com.agendamentoestetica.organization.enums.UnitColor;
import com.agendamentoestetica.organization.mapper.UnitMapper;
import com.agendamentoestetica.organization.repository.UnitRepository;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UnitService {

    private static final String ENTITY_TYPE = "unit";

    private final UnitRepository units;
    private final AuditTrail audit;

    public UnitService(UnitRepository units, AuditTrail audit) {
        this.units = units;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<UnitDtos.Response> list(Boolean active, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("name"));
        return PageResponse.of(
                active == null ? units.findAll(pageable) : units.findByActive(active, pageable),
                UnitMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UnitDtos.Response get(UUID id) {
        return UnitMapper.toResponse(find(id));
    }

    @Transactional
    public UnitDtos.Response create(UnitDtos.CreateRequest request) {
        String name = request.name().strip();
        requireFreeName(name, null);
        UnitColor color = request.color() == null ? UnitColor.PURPLE : request.color();
        Unit unit = units.saveAndFlush(
                new Unit(name, request.phone(), request.timeZone(), request.address(), color));
        audit.record(new AuditEntry(
                "unit.created",
                ENTITY_TYPE,
                unit.getId(),
                unit.getId(),
                AuditChanges.created(UnitMapper.toAuditState(unit))));
        return UnitMapper.toResponse(unit);
    }

    @Transactional
    public UnitDtos.Response update(UUID id, UnitDtos.UpdateRequest request) {
        Unit unit = find(id);
        unit.requireVersion(request.version());
        Map<String, Object> before = UnitMapper.toAuditState(unit);

        String name = request.name() == null ? unit.getName() : request.name().strip();
        requireFreeName(name, id);
        String phone = request.phone() == null ? unit.getPhone() : request.phone();
        unit.update(
                name,
                phone == null || phone.isEmpty() ? null : phone,
                request.timeZone() == null ? unit.getTimeZone() : request.timeZone(),
                request.address() == null ? unit.getAddress() : request.address(),
                request.active() == null ? unit.isActive() : request.active(),
                request.color() == null ? unit.getColor() : request.color());
        units.flush();

        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, UnitMapper.toAuditState(unit));
        if (!changes.isEmpty()) {
            audit.record(new AuditEntry("unit.updated", ENTITY_TYPE, id, id, changes));
        }
        return UnitMapper.toResponse(unit);
    }

    private Unit find(UUID id) {
        return units.findById(id).orElseThrow(() -> ApiException.notFound("Unidade não encontrada."));
    }

    private void requireFreeName(String name, UUID ownId) {
        units.findByName(name).filter(other -> !other.getId().equals(ownId)).ifPresent(other -> {
            throw ApiException.conflict("Já existe uma unidade com este nome.");
        });
    }
}
