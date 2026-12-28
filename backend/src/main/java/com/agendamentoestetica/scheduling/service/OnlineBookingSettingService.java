package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.scheduling.dto.OnlineBookingDtos;
import com.agendamentoestetica.scheduling.entity.OnlineBookingSetting;
import com.agendamentoestetica.scheduling.repository.OnlineBookingSettingRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** O que os clientes marcam sozinhos em cada unidade. */
@Service
public class OnlineBookingSettingService {

    private static final String MANAGE = "online-booking:manage";

    private final OnlineBookingSettingRepository settings;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public OnlineBookingSettingService(
            OnlineBookingSettingRepository settings, UnitDirectory units, AuditTrail audit) {
        this.settings = settings;
        this.units = units;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<OnlineBookingDtos.SettingResponse> list() {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        List<UnitSummary> managed = units.findActive().stream()
                .filter(unit -> scope.includes(unit.id()))
                .toList();
        Map<UUID, OnlineBookingSetting> found =
                find(managed.stream().map(UnitSummary::id).toList());
        return managed.stream().map(unit -> toResponse(unit, found.get(unit.id()))).toList();
    }

    @Transactional
    public OnlineBookingDtos.SettingResponse change(UUID unitId, OnlineBookingDtos.SettingRequest request) {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        UnitSummary unit = units.findByIds(List.of(unitId)).stream()
                .filter(found -> scope.includes(found.id()))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Unidade não encontrada."));
        OnlineBookingSetting setting = find(List.of(unitId)).get(unitId);
        Map<String, Object> before = state(setting);
        setting.update(request.enabled(), request.leadHours(), request.daysAhead());
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(setting));
        if (!changes.isEmpty()) {
            settings.save(setting);
            audit.record(new AuditEntry("unit.online_booking_changed", "unit", unitId, unitId, changes));
        }
        return toResponse(unit, setting);
    }

    /** Não confere permissões. Traz os valores iniciais de quem ainda não mudou nada. */
    @Transactional(readOnly = true)
    public Map<UUID, OnlineBookingSetting> find(Collection<UUID> unitIds) {
        Map<UUID, OnlineBookingSetting> found = settings.findAllById(unitIds).stream()
                .collect(Collectors.toMap(OnlineBookingSetting::getUnitId, Function.identity()));
        unitIds.forEach(id -> found.computeIfAbsent(id, OnlineBookingSetting::new));
        return found;
    }

    private static OnlineBookingDtos.SettingResponse toResponse(UnitSummary unit, OnlineBookingSetting setting) {
        return new OnlineBookingDtos.SettingResponse(
                unit, setting.isEnabled(), setting.getLeadHours(), setting.getDaysAhead());
    }

    private static Map<String, Object> state(OnlineBookingSetting setting) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("onlineBooking", setting.isEnabled());
        state.put("leadHours", setting.getLeadHours());
        state.put("daysAhead", setting.getDaysAhead());
        return state;
    }
}
