package com.agendamentoestetica.professional.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.professional.entity.Professional;
import com.agendamentoestetica.professional.repository.ProfessionalRepository;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ProfessionalNames implements EntityNames {

    private final ProfessionalRepository professionals;

    public ProfessionalNames(ProfessionalRepository professionals) {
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
