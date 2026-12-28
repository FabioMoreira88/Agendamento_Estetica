package com.agendamentoestetica.professional.internal;

import com.agendamentoestetica.shared.TextSearch;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

record ProfessionalFilter(String search, UUID unitId, UUID serviceId, Boolean active) {

    Specification<Professional> toSpecification(UnitScope scope) {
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
