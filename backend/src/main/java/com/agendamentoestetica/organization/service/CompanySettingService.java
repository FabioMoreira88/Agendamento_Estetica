package com.agendamentoestetica.organization.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.organization.CompanySettings;
import com.agendamentoestetica.organization.dto.CompanySettingDtos;
import com.agendamentoestetica.organization.entity.CompanySetting;
import com.agendamentoestetica.organization.repository.CompanySettingRepository;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanySettingService implements CompanySettings {

    private final CompanySettingRepository settings;
    private final AuditTrail audit;

    public CompanySettingService(CompanySettingRepository settings, AuditTrail audit) {
        this.settings = settings;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasCommissions() {
        return require().hasCommissions();
    }

    @Transactional
    public CompanySettingDtos.Response change(CompanySettingDtos.Request request) {
        CompanySetting setting = require();
        Map<String, Object> before = state(setting);
        setting.setCommissionsEnabled(request.commissionsEnabled());
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(setting));
        if (!changes.isEmpty()) {
            audit.record(new AuditEntry("company.settings_changed", "company", null, null, changes));
        }
        return new CompanySettingDtos.Response(setting.hasCommissions());
    }

    private CompanySetting require() {
        return settings.findById(CompanySetting.ID).orElseThrow();
    }

    private static Map<String, Object> state(CompanySetting setting) {
        return Map.of("commissionsEnabled", setting.hasCommissions());
    }
}
