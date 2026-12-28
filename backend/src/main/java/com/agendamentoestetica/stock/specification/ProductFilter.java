package com.agendamentoestetica.stock.specification;

import com.agendamentoestetica.shared.TextSearch;
import com.agendamentoestetica.stock.entity.Product;
import com.agendamentoestetica.stock.entity.StockBalance;
import com.agendamentoestetica.stock.entity.StockLot;
import com.agendamentoestetica.stock.enums.StockAlert;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** @param unitId unidade em que o aviso é procurado */
public record ProductFilter(String search, UUID categoryId, Boolean active, UUID unitId, StockAlert alert) {

    /** @param expiringUntil último dia em que um lote já conta como perto de vencer */
    public Specification<Product> toSpecification(LocalDate expiringUntil) {
        return (product, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                conditions.add(TextSearch.contains(cb, product.get("name"), search));
            }
            if (categoryId != null) {
                conditions.add(cb.equal(product.get("category").get("id"), categoryId));
            }
            if (active != null) {
                conditions.add(cb.equal(product.get("active"), active));
            }
            if (alert != null) {
                Subquery<Integer> balances = query.subquery(Integer.class);
                Root<StockBalance> balance = balances.from(StockBalance.class);
                Predicate alerted =
                        switch (alert) {
                            case NEGATIVE -> cb.lessThan(balance.<BigDecimal>get("quantity"), BigDecimal.ZERO);
                            case BELOW_MINIMUM ->
                                cb.lessThan(balance.<BigDecimal>get("quantity"), balance.<BigDecimal>get("minimum"));
                            case EXPIRING -> {
                                Subquery<Integer> lots = balances.subquery(Integer.class);
                                Root<StockLot> lot = lots.from(StockLot.class);
                                yield cb.exists(lots.select(cb.literal(1))
                                        .where(
                                                cb.equal(lot.get("balanceId"), balance.get("id")),
                                                cb.greaterThan(lot.<BigDecimal>get("quantity"), BigDecimal.ZERO),
                                                cb.lessThanOrEqualTo(
                                                        lot.<LocalDate>get("expiresOn"), expiringUntil)));
                            }
                        };
                conditions.add(cb.exists(balances.select(cb.literal(1))
                        .where(
                                cb.equal(balance.get("product"), product),
                                cb.equal(balance.get("unitId"), unitId),
                                alerted)));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
