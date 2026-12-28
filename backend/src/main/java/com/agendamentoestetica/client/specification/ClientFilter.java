package com.agendamentoestetica.client.specification;

import com.agendamentoestetica.client.entity.Client;
import com.agendamentoestetica.client.validation.Digits;
import com.agendamentoestetica.shared.TextSearch;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public record ClientFilter(String search, Boolean active) {

    /** Menos números que isso trariam quase todos os telefones. */
    private static final int MIN_DIGITS = 4;

    public Specification<Client> toSpecification() {
        return (client, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                List<Predicate> matches = new ArrayList<>();
                matches.add(TextSearch.contains(cb, client.get("name"), search));
                matches.add(TextSearch.contains(cb, client.get("email"), search));
                String digits = Digits.ofPhone(search);
                if (digits.length() >= MIN_DIGITS) {
                    matches.add(cb.like(client.get("phoneDigits"), "%" + digits + "%"));
                    matches.add(cb.like(client.get("whatsappDigits"), "%" + digits + "%"));
                    matches.add(cb.like(client.get("cpf"), digits + "%"));
                }
                conditions.add(cb.or(matches.toArray(Predicate[]::new)));
            }
            if (active != null) {
                conditions.add(cb.equal(client.get("active"), active));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
