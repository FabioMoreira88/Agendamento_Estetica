package com.agendamentoestetica.packages.listener;

import com.agendamentoestetica.packages.service.PackageSessionsService;
import com.agendamentoestetica.sales.SaleChanged;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PackageSaleListener {

    private final PackageSessionsService sessions;

    public PackageSaleListener(PackageSessionsService sessions) {
        this.sessions = sessions;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(SaleChanged changed) {
        if (changed.sale().packageId() != null) {
            sessions.update(changed.sale());
        }
    }
}
