package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.commission.CommissionLedger;
import com.agendamentoestetica.finance.dto.CashFlowDtos;
import com.agendamentoestetica.finance.entity.OpeningBalance;
import com.agendamentoestetica.finance.enums.CashFlowCategory;
import com.agendamentoestetica.finance.repository.CardReceivableRepository;
import com.agendamentoestetica.finance.repository.CardSettlementRepository;
import com.agendamentoestetica.finance.repository.MoneyMovementRepository;
import com.agendamentoestetica.finance.repository.OpeningBalanceRepository;
import com.agendamentoestetica.finance.repository.PayableRepository;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.SalesLedger;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dinheiro que entrou e saiu, e o que ainda deve entrar e sair. Tudo é calculado na hora, a partir do que já está
 * registrado, sem lançamento próprio.
 */
@Service
public class CashFlowService {

    public static final String MANAGE = "cash-flow:manage";

    private static final int MAX_DAYS = 366;

    private final MoneyMovementRepository movements;
    private final CardSettlementRepository settlements;
    private final CardReceivableRepository receivables;
    private final PayableRepository payables;
    private final OpeningBalanceRepository openingBalances;
    private final CommissionLedger commissions;
    private final SalesLedger sales;
    private final UnitDirectory units;

    public CashFlowService(
            MoneyMovementRepository movements,
            CardSettlementRepository settlements,
            CardReceivableRepository receivables,
            PayableRepository payables,
            OpeningBalanceRepository openingBalances,
            CommissionLedger commissions,
            SalesLedger sales,
            UnitDirectory units) {
        this.movements = movements;
        this.settlements = settlements;
        this.receivables = receivables;
        this.payables = payables;
        this.openingBalances = openingBalances;
        this.commissions = commissions;
        this.sales = sales;
        this.units = units;
    }

    /** @param amount negativo quando sai */
    private record Entry(UUID unitId, LocalDate day, CashFlowCategory category, BigDecimal amount, boolean expected) {}

    /** @param unitId nulo para todas as unidades ao alcance de quem consulta */
    @Transactional(readOnly = true)
    public CashFlowDtos.Response get(UUID unitId, LocalDate from, LocalDate to) {
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw ApiException.invalid("Escolha um período de até um ano, com o fim depois do início.");
        }
        Map<UUID, UnitSummary> visible = visibleUnits(units, unitId);
        Map<UUID, OpeningBalance> balances = openingBalances.findAllById(visible.keySet()).stream()
                .collect(Collectors.toMap(OpeningBalance::getUnitId, Function.identity()));

        // O saldo no começo do período depende do que aconteceu entre ele e o dia do saldo informado.
        LocalDate start = from;
        LocalDate end = to;
        for (OpeningBalance balance : balances.values()) {
            start = balance.getAsOf().isBefore(start) ? balance.getAsOf() : start;
            end = balance.getAsOf().isAfter(end) ? balance.getAsOf() : end;
        }
        List<Entry> entries = findEntries(visible, start, end);
        BigDecimal opening = openingBalance(visible.values(), balances, entries, from);
        List<Entry> inPeriod = entries.stream()
                .filter(entry -> !entry.day().isBefore(from) && !entry.day().isAfter(to))
                .toList();
        BigDecimal startingPoint = opening == null ? BigDecimal.ZERO : opening;
        return new CashFlowDtos.Response(
                from,
                to,
                opening,
                startingPoint.add(sum(inPeriod, entry -> true)),
                Stream.of(CashFlowCategory.values())
                        .map(category -> new CashFlowDtos.CategoryResponse(
                                category,
                                sum(inPeriod, entry -> entry.category() == category && !entry.expected()),
                                sum(inPeriod, entry -> entry.category() == category && entry.expected())))
                        .toList(),
                days(inPeriod, startingPoint),
                sales.sumUnpaid(visible.keySet()),
                commissions.sumPayable(visible.keySet()));
    }

    /** As unidades ao alcance de quem consulta, inclusive as desativadas, que podem ter movimento antigo. */
    static Map<UUID, UnitSummary> visibleUnits(UnitDirectory units, UUID unitId) {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        Map<UUID, UnitSummary> visible = units.findAll().stream()
                .filter(unit -> scope.includes(unit.id()) && (unitId == null || unitId.equals(unit.id())))
                .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        if (visible.isEmpty()) {
            throw ApiException.notFound("Unidade não encontrada.");
        }
        return visible;
    }

    /** O mesmo dia começa em instantes diferentes conforme o fuso. */
    static Map<ZoneId, List<UUID>> byZone(Collection<UnitSummary> units) {
        return units.stream()
                .collect(Collectors.groupingBy(
                        unit -> ZoneId.of(unit.timeZone()),
                        Collectors.mapping(UnitSummary::id, Collectors.toList())));
    }

    private List<Entry> findEntries(Map<UUID, UnitSummary> visible, LocalDate from, LocalDate to) {
        Set<UUID> unitIds = visible.keySet();
        List<Entry> entries = new ArrayList<>();
        byZone(visible.values()).forEach((zone, ids) -> movements
                .sumByDay(
                        ids,
                        zone.getId(),
                        from.atStartOfDay(zone).toInstant(),
                        to.plusDays(1).atStartOfDay(zone).toInstant())
                .forEach(total -> {
                    entries.add(done(
                            total.getUnitId(), total.getDay(), CashFlowCategory.RECEIPTS, total.getReceived()));
                    entries.add(done(
                            total.getUnitId(),
                            total.getDay(),
                            CashFlowCategory.REFUNDS,
                            total.getReturned().negate()));
                }));
        settlements
                .sumByDay(unitIds, from, to)
                .forEach(total -> entries.add(
                        done(total.unitId(), total.receivedOn(), CashFlowCategory.CARD_DEPOSITS, total.amount())));
        payables.sumPaid(unitIds, from, to)
                .forEach(total -> entries.add(done(
                        total.unitId(),
                        total.day(),
                        CashFlowCategory.EXPENSES,
                        total.amount().negate())));
        commissions
                .findPaid(unitIds, from, to)
                .forEach(total -> entries.add(done(
                        total.unitId(),
                        total.paidOn(),
                        CashFlowCategory.COMMISSIONS,
                        total.amount().negate())));

        Map<UUID, LocalDate> today = visible.values().stream()
                .collect(Collectors.toMap(UnitSummary::id, CardReceivableService::today));
        List<Entry> pending = new ArrayList<>();
        receivables
                .sumPending(unitIds)
                .forEach(total -> pending.add(new Entry(
                        total.unitId(), total.dueOn(), CashFlowCategory.CARD_DEPOSITS, total.net(), true)));
        payables.sumOpen(unitIds)
                .forEach(total -> pending.add(new Entry(
                        total.unitId(),
                        total.day(),
                        CashFlowCategory.EXPENSES,
                        total.amount().negate(),
                        true)));
        for (Entry entry : pending) {
            LocalDate unitToday = today.get(entry.unitId());
            // O que está atrasado ainda vai acontecer, então conta em hoje.
            LocalDate day = entry.day().isBefore(unitToday) ? unitToday : entry.day();
            if (!day.isBefore(from) && !day.isAfter(to)) {
                entries.add(new Entry(entry.unitId(), day, entry.category(), entry.amount(), true));
            }
        }
        return entries;
    }

    private static Entry done(UUID unitId, LocalDate day, CashFlowCategory category, BigDecimal amount) {
        return new Entry(unitId, day, category, amount, false);
    }

    /** Nulo quando falta o saldo de alguma unidade ativa, porque a soma das outras enganaria. */
    private static BigDecimal openingBalance(
            Collection<UnitSummary> visible, Map<UUID, OpeningBalance> balances, List<Entry> entries, LocalDate from) {
        if (balances.isEmpty()
                || visible.stream().anyMatch(unit -> unit.active() && !balances.containsKey(unit.id()))) {
            return null;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (OpeningBalance balance : balances.values()) {
            LocalDate asOf = balance.getAsOf();
            BigDecimal before = sum(
                    entries, entry -> entry.unitId().equals(balance.getUnitId()) && isWithin(entry.day(), asOf, from));
            BigDecimal after = sum(
                    entries, entry -> entry.unitId().equals(balance.getUnitId()) && isWithin(entry.day(), from, asOf));
            total = total.add(balance.getAmount()).add(before).subtract(after);
        }
        return total;
    }

    private static boolean isWithin(LocalDate day, LocalDate from, LocalDate until) {
        return !day.isBefore(from) && day.isBefore(until);
    }

    private static List<CashFlowDtos.DayResponse> days(List<Entry> entries, BigDecimal startingPoint) {
        SortedMap<LocalDate, List<Entry>> byDay = entries.stream()
                .filter(entry -> entry.amount().signum() != 0)
                .collect(Collectors.groupingBy(Entry::day, TreeMap::new, Collectors.toList()));
        List<CashFlowDtos.DayResponse> days = new ArrayList<>();
        BigDecimal balance = startingPoint;
        for (Map.Entry<LocalDate, List<Entry>> day : byDay.entrySet()) {
            List<Entry> ofDay = day.getValue();
            balance = balance.add(sum(ofDay, entry -> true));
            days.add(new CashFlowDtos.DayResponse(
                    day.getKey(),
                    sum(ofDay, entry -> !entry.expected() && entry.amount().signum() > 0),
                    sum(ofDay, entry -> !entry.expected() && entry.amount().signum() < 0)
                            .negate(),
                    sum(ofDay, entry -> entry.expected() && entry.amount().signum() > 0),
                    sum(ofDay, entry -> entry.expected() && entry.amount().signum() < 0)
                            .negate(),
                    balance));
        }
        return days;
    }

    private static BigDecimal sum(List<Entry> entries, Predicate<Entry> condition) {
        return entries.stream().filter(condition).map(Entry::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
