package com.agendamentoestetica.professional.specification;

import com.agendamentoestetica.professional.entity.Professional;
import com.agendamentoestetica.shared.TextSearch;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public record ProfessionalFilter(String search, UUID unitId, UUID serviceId, Boolean active) {

    public Specification<Professional> toSpecification(UnitScope scope) {
        return (professional, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (!scope.everywhere()) {
                conditions.add(cb.or(scope.unitIds().stream()
                        .map(id -> cb.isMember(id, professional.<Set<UUID>>get("unitIds")))
                        .toArray(Predicate[]::new)));
            }
            if (search != null && !search.isBlank()) {
                conditions.add(cb.or(
                        TextSearch.contains(cb, professional.get("name"), search),
                        TextSearch.contains(cb, professional.get("specialties"), search)));
            }
            if (unitId != null) {
                conditions.add(cb.isMember(unitId, professional.<Set<UUID>>get("unitIds")));
            }
            if (serviceId != null) {
                conditions.add(cb.isMember(serviceId, professional.<Set<UUID>>get("serviceIds")));
            }
            if (active != null) {
                conditions.add(cb.equal(professional.get("active"), active));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
