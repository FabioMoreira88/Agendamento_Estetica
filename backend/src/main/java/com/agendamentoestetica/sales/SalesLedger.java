package com.agendamentoestetica.sales;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.UUID;

/** Totais das contas para os demais módulos. Não confere permissões. */
public interface SalesLedger {

    /**
     * @param prices preços dos serviços, antes do desconto
     * @param keptDeposits sinais que ficaram com o estabelecimento
     */
    record Totals(BigDecimal prices, BigDecimal discounts, BigDecimal keptDeposits) {}

    /** Contas abertas e sinais retidos no período, sem incluir o instante final. */
    Totals sum(Collection<UUID> unitIds, Instant from, Instant until);

    /** Quanto os clientes ainda devem, em todas as contas. */
    BigDecimal sumUnpaid(Collection<UUID> unitIds);
}
