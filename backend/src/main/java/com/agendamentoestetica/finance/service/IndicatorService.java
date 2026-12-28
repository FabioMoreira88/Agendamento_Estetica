package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.commission.CommissionLedger;
import com.agendamentoestetica.finance.dto.IndicatorDtos;
import com.agendamentoestetica.finance.enums.ExpenseKind;
import com.agendamentoestetica.finance.repository.CardReceivableRepository;
import com.agendamentoestetica.finance.repository.CardSettlementRepository;
import com.agendamentoestetica.finance.repository.PayableRepository;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.packages.PackageLedger;
import com.agendamentoestetica.sales.SalesLedger;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resultado de um mês pelo que foi feito nele, e não pelo dinheiro que entrou. Impostos não são calculados: entram
 * como despesa, se forem registrados.
 */
@Service
public class IndicatorService {

    private final CardReceivableRepository receivables;
    private final CardSettlementRepository settlements;
    private final PayableRepository payables;
    private final CommissionLedger commissions;
    private final SalesLedger sales;
    private final PackageLedger packages;
    private final UnitDirectory units;

    public IndicatorService(
            CardReceivableRepository receivables,
            CardSettlementRepository settlements,
            PayableRepository payables,
            CommissionLedger commissions,
            SalesLedger sales,
            PackageLedger packages,
            UnitDirectory units) {
        this.receivables = receivables;
        this.settlements = settlements;
        this.payables = payables;
        this.commissions = commissions;
        this.sales = sales;
        this.packages = packages;
        this.units = units;
    }

    /** @param unitId nulo para todas as unidades ao alcance de quem consulta */
    @Transactional(readOnly = true)
    public IndicatorDtos.Response get(UUID unitId, YearMonth month) {
        Map<UUID, UnitSummary> visible = CashFlowService.visibleUnits(units, unitId);
        Set<UUID> unitIds = visible.keySet();
        LocalDate firstDay = month.atDay(1);
        LocalDate lastDay = month.atEndOfMonth();

        BigDecimal prices = BigDecimal.ZERO;
        BigDecimal discounts = BigDecimal.ZERO;
        BigDecimal keptDeposits = BigDecimal.ZERO;
        BigDecimal cardFees = settlements.sumShortfall(unitIds, firstDay, lastDay);
        for (Map.Entry<ZoneId, List<UUID>> zone :
                CashFlowService.byZone(visible.values()).entrySet()) {
            Instant from = firstDay.atStartOfDay(zone.getKey()).toInstant();
            Instant until = lastDay.plusDays(1).atStartOfDay(zone.getKey()).toInstant();
            SalesLedger.Totals totals = sales.sum(zone.getValue(), from, until);
            prices = prices.add(totals.prices());
            discounts = discounts.add(totals.discounts());
            keptDeposits = keptDeposits.add(totals.keptDeposits());
            cardFees = cardFees.add(receivables.sumFees(zone.getValue(), from, until));
        }
        BigDecimal earned = commissions.sumEarned(unitIds, firstDay, lastDay);
        Map<ExpenseKind, BigDecimal> expenses = payables.sumByKind(unitIds, firstDay).stream()
                .collect(Collectors.toMap(PayableRepository.KindTotal::kind, PayableRepository.KindTotal::amount));
        BigDecimal variable = expenses.getOrDefault(ExpenseKind.VARIABLE, BigDecimal.ZERO);
        BigDecimal fixed = expenses.getOrDefault(ExpenseKind.FIXED, BigDecimal.ZERO);

        BigDecimal packageSessions = packages.sumUsed(unitIds, firstDay, lastDay);
        BigDecimal gross = prices.add(packageSessions).add(keptDeposits);
        BigDecimal net = gross.subtract(discounts);
        BigDecimal margin = net.subtract(cardFees).subtract(earned).subtract(variable);
        BigDecimal profit = margin.subtract(fixed);
        return new IndicatorDtos.Response(
                month.toString(),
                gross,
                packageSessions,
                keptDeposits,
                discounts,
                net,
                cardFees,
                earned,
                variable,
                margin,
                percent(margin, net),
                fixed,
                profit,
                percent(profit, net));
    }

    private static BigDecimal percent(BigDecimal part, BigDecimal whole) {
        return whole.signum() == 0
                ? null
                : part.multiply(BigDecimal.valueOf(100)).divide(whole, 1, RoundingMode.HALF_UP);
    }
}
