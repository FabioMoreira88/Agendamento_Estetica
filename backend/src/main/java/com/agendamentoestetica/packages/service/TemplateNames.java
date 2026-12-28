package com.agendamentoestetica.packages.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.packages.entity.PackageTemplate;
import com.agendamentoestetica.packages.repository.PackageTemplateRepository;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class TemplateNames implements EntityNames {

    private final PackageTemplateRepository templates;

    public TemplateNames(PackageTemplateRepository templates) {
        this.templates = templates;
    }

    @Override
    public String entityType() {
        return TemplateService.ENTITY_TYPE;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return templates.findAllById(ids).stream()
                .collect(Collectors.toMap(PackageTemplate::getId, PackageTemplate::getName));
    }
}
