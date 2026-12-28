package com.agendamentoestetica.notifications.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.notifications.channel.NotificationChannel;
import com.agendamentoestetica.notifications.dto.NotificationDtos;
import com.agendamentoestetica.notifications.entity.NotificationSetting;
import com.agendamentoestetica.notifications.enums.Channel;
import com.agendamentoestetica.notifications.repository.NotificationSettingRepository;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationSettingService {

    private static final String MANAGE = "notification:manage";

    private final NotificationSettingRepository settings;
    private final UnitDirectory units;
    private final AuditTrail audit;
    private final Set<Channel> configured;

    public NotificationSettingService(
            NotificationSettingRepository settings,
            UnitDirectory units,
            AuditTrail audit,
            List<NotificationChannel> channels) {
        this.settings = settings;
        this.units = units;
        this.audit = audit;
        configured = channels.stream()
                .filter(NotificationChannel::isConfigured)
                .map(NotificationChannel::channel)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.SettingResponse> list() {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        Map<UUID, NotificationSetting> saved = settings.findAll().stream()
                .collect(Collectors.toMap(NotificationSetting::getUnitId, Function.identity()));
        return units.findActive().stream()
                .filter(unit -> scope.includes(unit.id()))
                .map(unit -> toResponse(
                        unit, saved.getOrDefault(unit.id(), new NotificationSetting(unit.id()))))
                .toList();
    }

    @Transactional
    public NotificationDtos.SettingResponse change(UUID unitId, NotificationDtos.SettingRequest request) {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        UnitSummary unit = units.findByIds(List.of(unitId)).stream()
                .filter(found -> scope.includes(found.id()))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Unidade não encontrada."));
        NotificationSetting setting =
                settings.findById(unitId).orElseGet(() -> new NotificationSetting(unitId));
        if (request.appEnabled() && !canEnable(setting, Channel.APP)) {
            throw ApiException.conflict("O servidor ainda não tem os avisos do aplicativo configurados.");
        }
        if (request.emailEnabled() && !canEnable(setting, Channel.EMAIL)) {
            throw ApiException.conflict("O servidor ainda não tem um serviço de e-mail configurado.");
        }
        if (request.whatsappEnabled() && !canEnable(setting, Channel.WHATSAPP)) {
            throw ApiException.conflict("O servidor ainda não tem o WhatsApp configurado.");
        }
        Map<String, Object> before = state(setting);
        setting.update(
                request.appEnabled(),
                request.emailEnabled(),
                request.whatsappEnabled(),
                request.reminderHours(),
                request.packageDays(),
                request.disabledTypes());
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(setting));
        if (!changes.isEmpty()) {
            settings.save(setting);
            audit.record(new AuditEntry("unit.notifications_changed", "unit", unitId, unitId, changes));
        }
        return toResponse(unit, setting);
    }

    private boolean canEnable(NotificationSetting setting, Channel channel) {
        return setting.isEnabled(channel) || configured.contains(channel);
    }

    private NotificationDtos.SettingResponse toResponse(UnitSummary unit, NotificationSetting setting) {
        return new NotificationDtos.SettingResponse(
                unit,
                setting.isEnabled(Channel.APP),
                configured.contains(Channel.APP),
                setting.isEnabled(Channel.EMAIL),
                configured.contains(Channel.EMAIL),
                setting.isEnabled(Channel.WHATSAPP),
                configured.contains(Channel.WHATSAPP),
                setting.getReminderHours(),
                setting.getPackageDays(),
                setting.getDisabledTypes().stream().sorted().toList());
    }

    private static Map<String, Object> state(NotificationSetting setting) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("appEnabled", setting.isEnabled(Channel.APP));
        state.put("emailEnabled", setting.isEnabled(Channel.EMAIL));
        state.put("whatsappEnabled", setting.isEnabled(Channel.WHATSAPP));
        state.put("reminderHours", setting.getReminderHours());
        state.put("packageDays", setting.getPackageDays());
        state.put("disabledTypes", setting.getDisabledTypes().stream().sorted().map(Enum::name).toList());
        return state;
    }
}
