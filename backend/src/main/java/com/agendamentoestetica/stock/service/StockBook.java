package com.agendamentoestetica.stock.service;

import com.agendamentoestetica.shared.exception.ApiException;
import com.agendamentoestetica.stock.entity.Product;
import com.agendamentoestetica.stock.entity.StockBalance;
import com.agendamentoestetica.stock.entity.StockLot;
import com.agendamentoestetica.stock.repository.ProductRepository;
import com.agendamentoestetica.stock.repository.StockBalanceRepository;
import com.agendamentoestetica.stock.repository.StockLotRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Trava os saldos e escolhe de onde sai cada produto. */
@Component
public class StockBook {

    private final ProductRepository products;
    private final StockBalanceRepository balances;
    private final StockLotRepository lots;

    public StockBook(ProductRepository products, StockBalanceRepository balances, StockLotRepository lots) {
        this.products = products;
        this.balances = balances;
        this.lots = lots;
    }

    /**
     * Os produtos são travados antes dos saldos, sempre na mesma ordem, para que duas mudanças não fiquem uma esperando
     * a outra. Um produto que nunca passou pela unidade ganha um saldo zerado.
     */
    Map<UUID, StockBalance> lock(UUID unitId, Collection<UUID> productIds) {
        Set<UUID> known = products.findForUse(productIds).stream()
                .filter(Product::isActive)
                .map(Product::getId)
                .collect(Collectors.toSet());
        if (!known.containsAll(productIds)) {
            throw ApiException.invalid("Escolha só produtos ativos.");
        }
        known.stream().sorted().forEach(id -> balances.createIfMissing(UUID.randomUUID(), unitId, id));
        return balances.findForChange(unitId, known).stream()
                .collect(Collectors.toMap(balance -> balance.getProduct().getId(), Function.identity()));
    }

    /** Lotes que ainda têm produto, começando pelo que vence antes. */
    List<StockLot> findLots(StockBalance balance) {
        return lots.findHeld(List.of(balance.getId()));
    }

    static BigDecimal withoutLot(StockBalance balance, List<StockLot> held) {
        return held.stream().map(StockLot::getQuantity).reduce(balance.getQuantity(), BigDecimal::subtract);
    }

    /** O mesmo código com a mesma validade continua o mesmo lote. */
    StockLot findOrCreateLot(StockBalance balance, String code, LocalDate expiresOn) {
        return lots.findByBalanceIdAndExpiresOn(balance.getId(), expiresOn).stream()
                .filter(lot -> Objects.equals(lot.getCode(), code))
                .findFirst()
                .orElseGet(() -> lots.save(new StockLot(balance.getId(), code, expiresOn)));
    }

    static String describe(Product product, BigDecimal quantity) {
        String measure =
                switch (product.getMeasure()) {
                    case UNIT -> "un";
                    case MILLILITER -> "ml";
                    case GRAM -> "g";
                };
        String number = quantity.stripTrailingZeros().toPlainString().replace('.', ',');
        return "%s %s de %s".formatted(number, measure, product.getName());
    }
}
