package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.finance.dto.CardDtos;
import com.agendamentoestetica.finance.entity.CardRate;
import com.agendamentoestetica.finance.entity.CardReceivable;
import com.agendamentoestetica.finance.entity.CardTerms;
import com.agendamentoestetica.finance.enums.CardReceivableStatus;
import com.agendamentoestetica.finance.repository.CardReceivableRepository;
import com.agendamentoestetica.finance.repository.CardTermsRepository;
import com.agendamentoestetica.finance.specification.CardReceivableFilter;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.MoneyMoved;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Gera as parcelas que a operadora deve depositar por cada venda no cartão ou por link. */
@Service
public class CardReceivableService {

    public static final String MANAGE = "card:manage";

    /** Formas em que o dinheiro não cai na hora, porque passa por uma operadora. */
    public static final Set<PaymentMethod> PAID_BY_OPERATOR =
            EnumSet.of(PaymentMethod.DEBIT_CARD, PaymentMethod.CREDIT_CARD, PaymentMethod.PAYMENT_LINK);

    private static final int DAYS_BETWEEN_INSTALLMENTS = 30;

    private final CardReceivableRepository receivables;
    private final CardTermsRepository terms;
    private final UnitDirectory units;

    public CardReceivableService(CardReceivableRepository receivables, CardTermsRepository terms, UnitDirectory units) {
        this.receivables = receivables;
        this.terms = terms;
        this.units = units;
    }

    @Transactional(readOnly = true)
    public PageResponse<CardDtos.ReceivableResponse> list(CardReceivableFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        Page<CardReceivable> found = receivables.findAll(
                filter.toSpecification(scope), PageRequest.of(page, size, Sort.by("dueOn", "id")));
        Map<UUID, UnitSummary> unitsById =
                units.findByIds(found.stream().map(CardReceivable::getUnitId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        return PageResponse.of(found, receivable -> toResponse(receivable, unitsById.get(receivable.getUnitId())));
    }

    /** @param unitId nulo para todas as unidades ao alcance de quem consulta */
    @Transactional(readOnly = true)
    public CardDtos.SummaryResponse summarize(UUID unitId) {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        Map<UUID, LocalDate> today = units.findAll().stream()
                .filter(unit -> scope.includes(unit.id()) && (unitId == null || unitId.equals(unit.id())))
                .collect(Collectors.toMap(UnitSummary::id, CardReceivableService::today));
        BigDecimal overdue = BigDecimal.ZERO;
        BigDecimal nextThirtyDays = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        for (CardReceivableRepository.DayTotal day : receivables.sumPending(today.keySet())) {
            LocalDate unitToday = today.get(day.unitId());
            total = total.add(day.net());
            if (day.dueOn().isBefore(unitToday)) {
                overdue = overdue.add(day.net());
            } else if (!day.dueOn().isAfter(unitToday.plusDays(30))) {
                nextThirtyDays = nextThirtyDays.add(day.net());
            }
        }
        return new CardDtos.SummaryResponse(overdue, nextThirtyDays, total);
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(MoneyMoved moved) {
        if (!PAID_BY_OPERATOR.contains(moved.method())) {
            return;
        }
        LocalDate today = today(units.findByIds(List.of(moved.unitId())).getFirst());
        if (moved.amount().signum() > 0) {
            generate(moved, today);
        } else {
            refund(moved, today);
        }
    }

    private void generate(MoneyMoved moved, LocalDate today) {
        Optional<CardTerms> agreed = terms.findById(moved.unitId());
        Optional<CardRate> rate = agreed.flatMap(found -> found.findRate(moved.method(), moved.installments()));
        boolean anticipated = agreed.map(CardTerms::isAnticipated).orElse(false);
        int days = rate.map(CardRate::days).orElse(moved.method() == PaymentMethod.DEBIT_CARD ? 1 : 30);
        // Os centavos que sobram da divisão ficam na primeira parcela, como na maquininha.
        BigDecimal share = moved.amount().divide(BigDecimal.valueOf(moved.installments()), 2, RoundingMode.DOWN);
        BigDecimal rest = moved.amount().subtract(share.multiply(BigDecimal.valueOf(moved.installments())));
        List<CardReceivable> generated = new ArrayList<>();
        for (int installment = 1; installment <= moved.installments(); installment++) {
            BigDecimal gross = installment == 1 ? share.add(rest) : share;
            if (gross.signum() == 0) {
                continue;
            }
            int wait = anticipated ? days : days + DAYS_BETWEEN_INSTALLMENTS * (installment - 1);
            generated.add(new CardReceivable(
                    moved,
                    installment,
                    gross,
                    rate.map(CardRate::percent).orElse(null),
                    nextWeekday(today.plusDays(wait))));
        }
        receivables.saveAll(generated);
    }

    /**
     * O estorno reduz as parcelas que ainda não caíram, na proporção de cada uma. O que passar delas já foi depositado,
     * então vira um desconto que a operadora fará nos próximos depósitos.
     */
    private void refund(MoneyMoved moved, LocalDate today) {
        BigDecimal left = moved.amount().negate();
        BigDecimal feePercent = null;
        if (moved.refundedPaymentId() != null) {
            List<CardReceivable> installments = receivables.findBySourceForChange(moved.refundedPaymentId());
            feePercent = installments.isEmpty() ? null : installments.getFirst().getFeePercent();
            List<CardReceivable> pending = installments.stream()
                    .filter(receivable -> receivable.getStatus() == CardReceivableStatus.PENDING)
                    .toList();
            BigDecimal open =
                    pending.stream().map(CardReceivable::getRemaining).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal excess = left.subtract(open).max(BigDecimal.ZERO);
            BigDecimal toSpread = left.subtract(excess);
            for (CardReceivable receivable : pending) {
                // Refazer a proporção a cada parcela distribui os centavos sem passar do valor de nenhuma.
                BigDecimal remaining = receivable.getRemaining();
                BigDecimal part = toSpread.multiply(remaining).divide(open, 2, RoundingMode.HALF_UP);
                receivable.refund(part);
                toSpread = toSpread.subtract(part);
                open = open.subtract(remaining);
            }
            left = excess;
        }
        if (left.signum() > 0) {
            receivables.save(new CardReceivable(moved, 1, left.negate(), feePercent, nextWeekday(today)));
        }
    }

    /** Depósitos não caem no fim de semana. Os feriados não são conhecidos. */
    private static LocalDate nextWeekday(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY ? date.plusDays(2) : day == DayOfWeek.SUNDAY ? date.plusDays(1) : date;
    }

    public static LocalDate today(UnitSummary unit) {
        return LocalDate.now(ZoneId.of(unit.timeZone()));
    }

    private static CardDtos.ReceivableResponse toResponse(CardReceivable receivable, UnitSummary unit) {
        CardReceivableStatus status = receivable.getStatus();
        return new CardDtos.ReceivableResponse(
                receivable.getId(),
                unit,
                receivable.getType(),
                receivable.getSubjectId(),
                receivable.getMethod(),
                receivable.getInstallment(),
                receivable.getInstallments(),
                receivable.getAuthorizationCode(),
                receivable.getSoldAt(),
                receivable.getRemaining(),
                receivable.getRefunded(),
                receivable.getFeePercent(),
                receivable.getFee(),
                receivable.getNet(),
                receivable.getDueOn(),
                status,
                status == CardReceivableStatus.PENDING && receivable.getDueOn().isBefore(today(unit)));
    }
}
