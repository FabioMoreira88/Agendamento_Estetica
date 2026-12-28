package com.agendamentoestetica.catalog.specification;

import com.agendamentoestetica.catalog.entity.OfferedService;
import com.agendamentoestetica.shared.TextSearch;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public record ServiceFilter(String search, UUID categoryId, Boolean active) {

    public Specification<OfferedService> toSpecification() {
        return (service, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                conditions.add(TextSearch.contains(cb, service.get("name").as(String.class), search));
            }
            if (categoryId != null) {
                conditions.add(cb.equal(service.get("categoryId"), categoryId));
            }
            if (active != null) {
                conditions.add(cb.equal(service.get("active"), active));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
