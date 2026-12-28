package com.agendamentoestetica.sales.service;

import com.agendamentoestetica.sales.SalesLedger;
import com.agendamentoestetica.sales.repository.DepositRepository;
import com.agendamentoestetica.sales.repository.SaleRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SalesLedgerService implements SalesLedger {

    private final SaleRepository sales;
    private final DepositRepository deposits;

    public SalesLedgerService(SaleRepository sales, DepositRepository deposits) {
        this.sales = sales;
        this.deposits = deposits;
    }

    @Override
    public Totals sum(Collection<UUID> unitIds, Instant from, Instant until) {
        SaleRepository.PriceTotal total = sales.sumPrices(unitIds, from, until);
        return new Totals(total.prices(), total.discounts(), deposits.sumKept(unitIds, from, until));
    }

    @Override
    public BigDecimal sumUnpaid(Collection<UUID> unitIds) {
        return sales.sumUnpaid(unitIds);
    }
}
