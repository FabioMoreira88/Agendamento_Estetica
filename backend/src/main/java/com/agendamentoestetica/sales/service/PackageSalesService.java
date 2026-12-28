package com.agendamentoestetica.sales.service;

import com.agendamentoestetica.sales.ChargedSale;
import com.agendamentoestetica.sales.PackageSales;
import com.agendamentoestetica.sales.SaleChanged;
import com.agendamentoestetica.sales.entity.Payment;
import com.agendamentoestetica.sales.entity.Refund;
import com.agendamentoestetica.sales.entity.Sale;
import com.agendamentoestetica.sales.entity.SaleItem;
import com.agendamentoestetica.sales.mapper.SaleMapper;
import com.agendamentoestetica.sales.repository.SaleRepository;
import com.agendamentoestetica.shared.CurrentUser;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class PackageSalesService implements PackageSales {

    private final SaleRepository sales;
    private final ClientCreditService credits;
    private final ApplicationEventPublisher events;

    public PackageSalesService(SaleRepository sales, ClientCreditService credits, ApplicationEventPublisher events) {
        this.sales = sales;
        this.credits = credits;
        this.events = events;
    }

    @Override
    public ChargedSale open(UUID packageId, UUID unitId, UUID clientId, List<PackagedService> services) {
        List<SaleItem> items = new ArrayList<>();
        for (PackagedService service : services) {
            items.add(new SaleItem(items.size(), service.serviceId(), null, service.description(), service.price()));
        }
        return SaleMapper.toCharged(sales.saveAndFlush(Sale.ofPackage(unitId, clientId, packageId, items)));
    }

    @Override
    public List<ChargedSale> findByPackages(Collection<UUID> packageIds) {
        return sales.findByPackageIdIn(packageIds).stream()
                .map(SaleMapper::toCharged)
                .toList();
    }

    @Override
    public Optional<ChargedSale> findForChange(UUID packageId) {
        return sales.findByPackageForChange(packageId).map(SaleMapper::toCharged);
    }

    @Override
    public ChargedSale cancel(UUID packageId, BigDecimal used, String reason) {
        Sale sale = sales.findByPackageForChange(packageId).orElseThrow();
        BigDecimal excess = sale.getPaid().subtract(used).max(BigDecimal.ZERO);
        for (Payment payment : sale.getPayments().reversed()) {
            BigDecimal amount = payment.getRefundable().min(excess);
            if (amount.signum() > 0) {
                UUID actorId = CurrentUser.id().orElseThrow();
                sale.refund(payment, new Refund(UUID.randomUUID(), amount, reason, actorId, true));
                credits.returnFromSale(sale, payment, amount, reason);
                excess = excess.subtract(amount);
            }
        }
        sale.cancelDownTo(used);
        sales.flush();
        ChargedSale charged = SaleMapper.toCharged(sale);
        events.publishEvent(new SaleChanged(charged));
        return charged;
    }
}
