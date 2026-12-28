package com.agendamentoestetica.sales.listener;

import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.sales.entity.Sale;
import com.agendamentoestetica.sales.entity.SaleItem;
import com.agendamentoestetica.sales.repository.SaleRepository;
import com.agendamentoestetica.sales.service.DepositService;
import com.agendamentoestetica.scheduling.ClientArrived;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Abre a conta na chegada do cliente, para que nenhum atendimento fique sem cobrança. */
@Component
public class SaleOpening {

    private final SaleRepository sales;
    private final ServiceCatalog catalog;
    private final DepositService deposits;

    public SaleOpening(SaleRepository sales, ServiceCatalog catalog, DepositService deposits) {
        this.sales = sales;
        this.catalog = catalog;
        this.deposits = deposits;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void open(ClientArrived arrival) {
        Map<UUID, String> names = catalog
                .findByIds(arrival.services().stream()
                        .map(ClientArrived.AttendedService::serviceId)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ServiceSummary::id, ServiceSummary::name));
        List<SaleItem> items = new ArrayList<>();
        for (ClientArrived.AttendedService service : arrival.services()) {
            items.add(new SaleItem(
                    items.size(),
                    service.serviceId(),
                    service.professionalId(),
                    names.get(service.serviceId()),
                    service.price()));
        }
        Sale sale = sales.save(new Sale(arrival.unitId(), arrival.clientId(), arrival.appointmentId(), items));
        deposits.applyTo(sale);
    }
}
