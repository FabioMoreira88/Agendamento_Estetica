package com.agendamentoestetica.finance.specification;

import com.agendamentoestetica.finance.entity.Supplier;
import com.agendamentoestetica.shared.TextSearch;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public record SupplierFilter(String search, Boolean active) {

    public Specification<Supplier> toSpecification() {
        return (supplier, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                Predicate byName = TextSearch.contains(cb, supplier.get("name"), search);
                String document = Supplier.withoutPunctuation(search);
                conditions.add(
                        document.isEmpty()
                                ? byName
                                : cb.or(byName, TextSearch.contains(cb, supplier.get("document"), document)));
            }
            if (active != null) {
                conditions.add(cb.equal(supplier.get("active"), active));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
