package com.agendamentoestetica.packages.service;

import com.agendamentoestetica.packages.PackageLedger;
import com.agendamentoestetica.packages.repository.ClientPackageRepository;
import com.agendamentoestetica.packages.repository.PackageSessionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PackageLedgerService implements PackageLedger {

    private final PackageSessionRepository sessions;
    private final ClientPackageRepository packages;

    public PackageLedgerService(PackageSessionRepository sessions, ClientPackageRepository packages) {
        this.sessions = sessions;
        this.packages = packages;
    }

    @Override
    public List<ExpiringPackage> findExpiring(UUID unitId, LocalDate from, LocalDate to) {
        return packages.findByUnitIdAndCancelledAtIsNullAndExpiresOnBetweenOrderByExpiresOnAscIdAsc(unitId, from, to)
                .stream()
                .filter(sold -> sold.getRemaining() > 0)
                .map(sold -> new ExpiringPackage(
                        sold.getId(), sold.getClientId(), sold.getExpiresOn(), sold.getRemaining()))
                .toList();
    }

    @Override
    public BigDecimal sumUsed(Collection<UUID> unitIds, LocalDate from, LocalDate to) {
        return sessions.sumUsed(unitIds, from, to);
    }
}
