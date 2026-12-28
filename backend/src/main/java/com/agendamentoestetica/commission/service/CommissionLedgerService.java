package com.agendamentoestetica.commission.service;

import com.agendamentoestetica.commission.CommissionLedger;
import com.agendamentoestetica.commission.repository.CommissionPayoutRepository;
import com.agendamentoestetica.commission.repository.CommissionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CommissionLedgerService implements CommissionLedger {

    private final CommissionRepository commissions;
    private final CommissionPayoutRepository payouts;

    public CommissionLedgerService(CommissionRepository commissions, CommissionPayoutRepository payouts) {
        this.commissions = commissions;
        this.payouts = payouts;
    }

    @Override
    public List<DayTotal> findPaid(Collection<UUID> unitIds, LocalDate from, LocalDate to) {
        return payouts.sumByDay(unitIds, from, to);
    }

    @Override
    public BigDecimal sumEarned(Collection<UUID> unitIds, LocalDate from, LocalDate to) {
        return commissions.sumEarned(unitIds, from, to);
    }

    @Override
    public BigDecimal sumPayable(Collection<UUID> unitIds) {
        return commissions.sumPayable(unitIds);
    }
}
