package com.agendamentoestetica.packages.service;

import com.agendamentoestetica.packages.ChargedSession;
import com.agendamentoestetica.packages.PackageSessions;
import com.agendamentoestetica.packages.SessionsChanged;
import com.agendamentoestetica.packages.entity.ClientPackage;
import com.agendamentoestetica.packages.entity.PackageItem;
import com.agendamentoestetica.packages.entity.PackageSession;
import com.agendamentoestetica.packages.repository.ClientPackageRepository;
import com.agendamentoestetica.packages.repository.PackageSessionRepository;
import com.agendamentoestetica.sales.ChargedSale;
import com.agendamentoestetica.sales.PackageSales;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Mantém o valor das sessões usadas de acordo com a conta do pacote. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class PackageSessionsService implements PackageSessions {

    private final PackageSessionRepository sessions;
    private final ClientPackageRepository packages;
    private final PackageSales sales;
    private final ApplicationEventPublisher events;

    public PackageSessionsService(
            PackageSessionRepository sessions,
            ClientPackageRepository packages,
            PackageSales sales,
            ApplicationEventPublisher events) {
        this.sessions = sessions;
        this.packages = packages;
        this.sales = sales;
        this.events = events;
    }

    @Override
    public List<ChargedSession> findByAppointmentForChange(UUID appointmentId) {
        List<UUID> packageIds = sessions.findPackageIds(appointmentId).stream().sorted().toList();
        Map<UUID, ChargedSale> charged = new HashMap<>();
        for (UUID packageId : packageIds) {
            charged.put(packageId, sales.findForChange(packageId).orElseThrow());
        }
        Map<UUID, PackageItem> items = itemsOf(packages.findAllById(packageIds));
        return sessions.findByAppointmentIdOrderByIdAsc(appointmentId).stream()
                .map(session -> toCharged(
                        session, items.get(session.getItemId()), charged.get(session.getPackageId())))
                .toList();
    }

    public void update(ChargedSale sale) {
        List<PackageSession> used = sessions.findByPackageIdOrderByCreatedAtAscIdAsc(sale.packageId());
        if (used.isEmpty()) {
            return;
        }
        Map<UUID, PackageItem> items = itemsOf(packages.findAllById(List.of(sale.packageId())));
        for (PackageSession session : used) {
            BigDecimal price = CoverageService.priceOf(sale, session.getServiceId());
            session.setValue(items.get(session.getItemId()).valueOf(session.getNumber(), price));
        }
        sessions.flush();
        events.publishEvent(new SessionsChanged(used.stream()
                .map(session -> toCharged(session, items.get(session.getItemId()), sale))
                .toList()));
    }

    private static Map<UUID, PackageItem> itemsOf(List<ClientPackage> sold) {
        return sold.stream()
                .flatMap(each -> each.getItems().stream())
                .collect(Collectors.toMap(PackageItem::getId, Function.identity()));
    }

    private static ChargedSession toCharged(PackageSession session, PackageItem item, ChargedSale sale) {
        return new ChargedSession(
                session.getId(),
                session.getUnitId(),
                session.getAppointmentId(),
                session.getServiceId(),
                session.getProfessionalId(),
                "%s (sessão %d de %d)".formatted(item.getDescription(), session.getNumber(), item.getSessions()),
                session.getValue(),
                sale.total(),
                sale.paid());
    }
}
