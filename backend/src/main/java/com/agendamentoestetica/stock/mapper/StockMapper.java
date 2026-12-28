package com.agendamentoestetica.stock.mapper;

import com.agendamentoestetica.stock.dto.StockDtos;
import com.agendamentoestetica.stock.entity.Product;
import com.agendamentoestetica.stock.entity.StockBalance;
import com.agendamentoestetica.stock.entity.StockLot;
import com.agendamentoestetica.stock.enums.StockAlert;
import com.agendamentoestetica.stock.repository.StockBalanceRepository;
import com.agendamentoestetica.stock.repository.StockLotRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class StockMapper {

    private final StockBalanceRepository balances;
    private final StockLotRepository lots;

    public StockMapper(StockBalanceRepository balances, StockLotRepository lots) {
        this.balances = balances;
        this.lots = lots;
    }

    /**
     * Um produto que nunca passou pela unidade aparece com saldo zero.
     *
     * @param expiringUntil último dia em que um lote já conta como perto de vencer
     */
    public Map<UUID, StockDtos.Response> toResponses(
            UUID unitId, List<Product> products, LocalDate today, LocalDate expiringUntil) {
        Map<UUID, StockBalance> byProduct =
                balances.findByProducts(unitId, products.stream().map(Product::getId).toList()).stream()
                        .collect(Collectors.toMap(
                                balance -> balance.getProduct().getId(), Function.identity()));
        Map<UUID, List<StockLot>> held =
                lots.findHeld(byProduct.values().stream().map(StockBalance::getId).toList()).stream()
                        .collect(Collectors.groupingBy(StockLot::getBalanceId));
        return products.stream()
                .collect(Collectors.toMap(Product::getId, product -> {
                    StockBalance balance = byProduct.get(product.getId());
                    return balance == null
                            ? empty(product)
                            : toResponse(
                                    product,
                                    balance,
                                    held.getOrDefault(balance.getId(), List.of()),
                                    today,
                                    expiringUntil);
                }));
    }

    private static StockDtos.Response empty(Product product) {
        BigDecimal none = BigDecimal.ZERO;
        return new StockDtos.Response(
                ProductMapper.toResponse(product), none, none, none, none, List.of(), none, List.of());
    }

    private static StockDtos.Response toResponse(
            Product product, StockBalance balance, List<StockLot> lots, LocalDate today, LocalDate expiringUntil) {
        List<StockAlert> alerts = new ArrayList<>();
        if (balance.getQuantity().signum() < 0) {
            alerts.add(StockAlert.NEGATIVE);
        }
        if (balance.getQuantity().compareTo(balance.getMinimum()) < 0) {
            alerts.add(StockAlert.BELOW_MINIMUM);
        }
        if (lots.stream().anyMatch(lot -> !lot.getExpiresOn().isAfter(expiringUntil))) {
            alerts.add(StockAlert.EXPIRING);
        }
        return new StockDtos.Response(
                ProductMapper.toResponse(product),
                balance.getQuantity(),
                balance.getMinimum(),
                balance.getAverageCost(),
                balance.getValue(),
                lots.stream()
                        .map(lot -> new StockDtos.LotResponse(
                                lot.getId(),
                                lot.getCode(),
                                lot.getExpiresOn(),
                                lot.getQuantity(),
                                lot.getExpiresOn().isBefore(today)))
                        .toList(),
                lots.stream().map(StockLot::getQuantity).reduce(balance.getQuantity(), BigDecimal::subtract),
                alerts);
    }
}
