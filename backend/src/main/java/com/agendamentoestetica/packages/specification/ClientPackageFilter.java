package com.agendamentoestetica.packages.specification;

import com.agendamentoestetica.organization.UnitFilters;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.packages.entity.ClientPackage;
import com.agendamentoestetica.packages.entity.PackageItem;
import com.agendamentoestetica.packages.enums.PackageStatus;
import com.agendamentoestetica.shared.UnitScope;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public record ClientPackageFilter(UUID unitId, UUID clientId, PackageStatus status) {

    /**
     * O histórico do cliente é da empresa inteira, então a busca por cliente mostra também os vendidos nas outras.
     *
     * @param units todas, para saber que dia é em cada uma
     */
    public Specification<ClientPackage> toSpecification(UnitScope scope, List<UnitSummary> units) {
        return (sold, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (clientId == null) {
                conditions.add(UnitFilters.inScope(sold.get("unitId"), scope, cb));
            } else {
                conditions.add(cb.equal(sold.get("clientId"), clientId));
            }
            if (unitId != null) {
                conditions.add(cb.equal(sold.get("unitId"), unitId));
            }
            if (status != null) {
                Subquery<Integer> remaining = query.subquery(Integer.class);
                Root<ClientPackage> same = remaining.correlate(sold);
                Join<ClientPackage, PackageItem> item = same.join("items");
                remaining.select(cb.literal(1)).where(cb.lessThan(item.get("used"), item.<Integer>get("sessions")));
                Predicate open = cb.and(cb.isNull(sold.get("cancelledAt")), cb.exists(remaining));
                Predicate expired = cb.or(units.stream()
                        .map(unit -> cb.and(
                                cb.equal(sold.get("unitId"), unit.id()),
                                cb.lessThan(sold.get("expiresOn"), LocalDate.now(ZoneId.of(unit.timeZone())))))
                        .toArray(Predicate[]::new));
                conditions.add(
                        switch (status) {
                            case CANCELLED -> cb.isNotNull(sold.get("cancelledAt"));
                            case FINISHED -> cb.and(cb.isNull(sold.get("cancelledAt")), cb.not(cb.exists(remaining)));
                            case EXPIRED -> cb.and(open, expired);
                            case ACTIVE -> cb.and(open, cb.not(expired));
                        });
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
