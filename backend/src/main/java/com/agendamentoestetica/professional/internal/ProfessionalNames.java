package com.agendamentoestetica.professional.internal;

import com.agendamentoestetica.audit.EntityNames;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
class ProfessionalNames implements EntityNames {

    private final ProfessionalRepository professionals;

    ProfessionalNames(ProfessionalRepository professionals) {
        this.professionals = professionals;
    }

    @Override
    public String entityType() {
        return "professional";
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return professionals.findAllById(ids).stream()
                .collect(Collectors.toMap(Professional::getId, Professional::getName));
    }
}
