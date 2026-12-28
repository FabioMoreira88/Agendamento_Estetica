package com.agendamentoestetica.identity.specification;

import com.agendamentoestetica.identity.entity.AppUser;
import com.agendamentoestetica.identity.entity.RoleAssignment;
import com.agendamentoestetica.identity.enums.RoleCode;
import com.agendamentoestetica.shared.TextSearch;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public record UserFilter(String search, RoleCode role, UUID unitId, Boolean active) {

    public Specification<AppUser> toSpecification(UnitScope scope) {
        return (user, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                conditions.add(cb.or(
                        TextSearch.contains(cb, user.get("name"), search),
                        TextSearch.contains(cb, user.get("email").as(String.class), search)));
            }
            if (active != null) {
                conditions.add(cb.equal(user.get("active"), active));
            }
            if (role == null) {
                conditions.add(cb.or(
                        cb.not(cb.exists(withRole(user, query, cb, true))),
                        cb.exists(withRole(user, query, cb, false))));
            }
            if (role != null || unitId != null || !scope.everywhere()) {
                conditions.add(cb.exists(matchingAssignment(user, query, cb, scope)));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }

    /** Sem um perfil escolhido, quem é só cliente fica fora, para não esconder a equipe entre todas as contas. */
    private static Subquery<UUID> withRole(
            Root<AppUser> user, CriteriaQuery<?> query, CriteriaBuilder cb, boolean client) {
        Subquery<UUID> subquery = query.subquery(UUID.class);
        Root<RoleAssignment> assignment = subquery.from(RoleAssignment.class);
        Predicate isClient = cb.equal(assignment.get("role"), RoleCode.CLIENT);
        return subquery.select(assignment.get("id"))
                .where(cb.equal(assignment.get("userId"), user.get("id")), client ? isClient : cb.not(isClient));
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
}
