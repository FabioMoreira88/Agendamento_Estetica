package com.agendamentoestetica.sales.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.sales.entity.Sale;
import com.agendamentoestetica.sales.repository.SaleRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Na auditoria, a conta aparece com o nome do cliente. */
@Component
public class SaleNames implements EntityNames {

    private final SaleRepository sales;
    private final ClientDirectory clients;

    public SaleNames(SaleRepository sales, ClientDirectory clients) {
        this.sales = sales;
        this.clients = clients;
    }

    @Override
    public String entityType() {
        return SaleService.ENTITY_TYPE;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        List<Sale> found = sales.findAllById(ids);
        Map<UUID, String> names =
                clients.findByIds(found.stream().map(Sale::getClientId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(ClientSummary::id, ClientSummary::name));
        return found.stream().collect(Collectors.toMap(Sale::getId, sale -> names.get(sale.getClientId())));
    }
}
