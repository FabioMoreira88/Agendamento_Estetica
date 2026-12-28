package com.agendamentoestetica.packages.service;

import com.agendamentoestetica.packages.PackageLedger;
import com.agendamentoestetica.packages.repository.PackageSessionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PackageLedgerService implements PackageLedger {

    private final PackageSessionRepository sessions;

    public PackageLedgerService(PackageSessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    public BigDecimal sumUsed(Collection<UUID> unitIds, LocalDate from, LocalDate to) {
        return sessions.sumUsed(unitIds, from, to);
    }
}
