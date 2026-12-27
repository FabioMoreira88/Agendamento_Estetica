package com.agendamentoestetica.identity.internal;

import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

record UserFilter(String search, RoleCode role, UUID unitId, Boolean active) {

    Specification<AppUser> toSpecification(UnitScope scope) {
        return (user, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                Expression<String> pattern = plain(cb, cb.literal("%" + escape(search.strip()) + "%"));
                conditions.add(cb.or(
                        cb.like(plain(cb, user.get("name")), pattern, '\\'),
                        cb.like(plain(cb, user.get("email").as(String.class)), pattern, '\\')));
            }
            if (active != null) {
                conditions.add(cb.equal(user.get("active"), active));
            }
            if (role != null || unitId != null || !scope.everywhere()) {
                conditions.add(cb.exists(matchingAssignment(user, query, cb, scope)));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }

    /** As condições valem para a mesma atribuição: o perfil procurado precisa estar em uma unidade visível. */
    private Subquery<UUID> matchingAssignment(
            Root<AppUser> user, CriteriaQuery<?> query, CriteriaBuilder cb, UnitScope scope) {
        Subquery<UUID> subquery = query.subquery(UUID.class);
        Root<RoleAssignment> assignment = subquery.from(RoleAssignment.class);
        List<Predicate> conditions = new ArrayList<>();
        conditions.add(cb.equal(assignment.get("userId"), user.get("id")));
        if (role != null) {
            conditions.add(cb.equal(assignment.get("role"), role));
        }
        if (unitId != null) {
            conditions.add(cb.equal(assignment.get("unitId"), unitId));
        }
        if (!scope.everywhere()) {
            conditions.add(assignment.get("unitId").in(scope.unitIds()));
        }
        return subquery.select(assignment.get("id")).where(conditions.toArray(Predicate[]::new));
    }

    /** Ignora acentos e maiúsculas, para que "joao" encontre "João". */
    private static Expression<String> plain(CriteriaBuilder cb, Expression<String> text) {
        return cb.function("unaccent", String.class, cb.lower(text));
    }

    private static String escape(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
