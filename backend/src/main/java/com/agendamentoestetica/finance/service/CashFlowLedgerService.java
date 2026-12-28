package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.finance.CashFlowLedger;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class CashFlowLedgerService implements CashFlowLedger {

    private final CashFlowService cashFlow;

    public CashFlowLedgerService(CashFlowService cashFlow) {
        this.cashFlow = cashFlow;
    }

    @Override
    public List<Day> findDays(UUID unitId, LocalDate from, LocalDate to) {
        return cashFlow.get(unitId, from, to).days().stream()
                .map(day -> new Day(
                        day.day(), day.received(), day.paid(), day.expectedIn(), day.expectedOut(), day.balance()))
                .toList();
    }
}
