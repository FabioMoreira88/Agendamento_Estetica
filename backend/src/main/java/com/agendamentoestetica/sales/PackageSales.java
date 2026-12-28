package com.agendamentoestetica.sales;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Contas dos pacotes de sessões. Não confere permissões. */
public interface PackageSales {

    /** Abre a conta, na transação da venda. */
    ChargedSale open(UUID packageId, UUID unitId, UUID clientId, List<PackagedService> services);

    List<ChargedSale> findByPackages(Collection<UUID> packageIds);

    /** Impede que a conta mude até o fim da transação atual. */
    Optional<ChargedSale> findForChange(UUID packageId);

    /**
     * Encerra a conta pelo que foi usado. O que o cliente pagou a mais vira crédito dele.
     *
     * @param used valor das sessões usadas
     */
    ChargedSale cancel(UUID packageId, BigDecimal used, String reason);

    /** @param price preço de todas as sessões do serviço */
    record PackagedService(UUID serviceId, String description, BigDecimal price) {}
}
