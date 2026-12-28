package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.finance.dto.PayableDtos;
import com.agendamentoestetica.finance.entity.ExpenseCategory;
import com.agendamentoestetica.finance.entity.Payable;
import com.agendamentoestetica.finance.entity.PayablePayment;
import com.agendamentoestetica.finance.entity.Supplier;
import com.agendamentoestetica.finance.enums.PayableStatus;
import com.agendamentoestetica.finance.mapper.PayableMapper;
import com.agendamentoestetica.finance.repository.ExpenseCategoryRepository;
import com.agendamentoestetica.finance.repository.PayableRepository;
import com.agendamentoestetica.finance.repository.SupplierRepository;
import com.agendamentoestetica.finance.specification.PayableFilter;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contas a pagar. As comissões têm o próprio módulo e não são lançadas aqui. */
@Service
public class PayableService {

    public static final String MANAGE = "payable:manage";
    static final String ENTITY_TYPE = "payable";

    private final PayableRepository payables;
    private final ExpenseCategoryRepository categories;
    private final SupplierRepository suppliers;
    private final PayableMapper mapper;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public PayableService(
            PayableRepository payables,
            ExpenseCategoryRepository categories,
            SupplierRepository suppliers,
            PayableMapper mapper,
            UnitDirectory units,
            AuditTrail audit) {
        this.payables = payables;
        this.categories = categories;
        this.suppliers = suppliers;
        this.mapper = mapper;
        this.units = units;
        this.audit = audit;
    }

    /** Em aberto, começa pelo que vence antes. Nas demais, pelas mais recentes. */
    @Transactional(readOnly = true)
    public PageResponse<PayableDtos.Response> list(PayableFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        Sort.Direction direction = filter.status() == PayableStatus.OPEN ? Sort.Direction.ASC : Sort.Direction.DESC;
        Page<Payable> found = payables.findAll(
                filter.toSpecification(scope), PageRequest.of(page, size, Sort.by(direction, "dueOn", "id")));
        Map<UUID, PayableDtos.Response> responses = mapper.toResponses(found.getContent());
        return PageResponse.of(found, payable -> responses.get(payable.getId()));
    }

    /** @param unitId nulo para todas as unidades ao alcance de quem consulta */
    @Transactional(readOnly = true)
    public PayableDtos.SummaryResponse summarize(UUID unitId) {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        Map<UUID, LocalDate> today = units.findAll().stream()
                .filter(unit -> scope.includes(unit.id()) && (unitId == null || unitId.equals(unit.id())))
                .collect(Collectors.toMap(UnitSummary::id, CardReceivableService::today));
        BigDecimal overdue = BigDecimal.ZERO;
        BigDecimal nextSevenDays = BigDecimal.ZERO;
        BigDecimal nextThirtyDays = BigDecimal.ZERO;
        for (PayableRepository.DayTotal day : payables.sumOpen(today.keySet())) {
            LocalDate unitToday = today.get(day.unitId());
            if (day.dueOn().isBefore(unitToday)) {
                overdue = overdue.add(day.amount());
                continue;
            }
            if (!day.dueOn().isAfter(unitToday.plusDays(7))) {
                nextSevenDays = nextSevenDays.add(day.amount());
            }
            if (!day.dueOn().isAfter(unitToday.plusDays(30))) {
                nextThirtyDays = nextThirtyDays.add(day.amount());
            }
        }
        return new PayableDtos.SummaryResponse(overdue, nextSevenDays, nextThirtyDays);
    }

    @Transactional(readOnly = true)
    public PayableDtos.Response get(UUID id) {
        return respond(requireInScope(payables.findById(id)));
    }

    /** Com repetição, cada mês vira uma conta própria. Devolve a primeira. */
    @Transactional
    public PayableDtos.Response create(PayableDtos.CreateRequest request) {
        if (!CurrentUser.requireScope(MANAGE).includes(request.unitId())
                || units.findActive().stream().noneMatch(unit -> unit.id().equals(request.unitId()))) {
            throw ApiException.notFound("Unidade não encontrada.");
        }
        requireActiveCategory(request.categoryId());
        requireActiveSupplier(request.supplierId());
        YearMonth reference = request.referenceMonth() == null
                ? YearMonth.from(request.dueOn())
                : YearMonth.parse(request.referenceMonth());
        int months = request.months() == null ? 1 : request.months();
        UUID seriesId = months == 1 ? null : UUID.randomUUID();
        List<Payable> created = new ArrayList<>();
        for (int month = 0; month < months; month++) {
            Payable payable = new Payable(request.unitId(), seriesId, month + 1, months);
            payable.update(
                    request.categoryId(),
                    request.supplierId(),
                    request.description().strip(),
                    optional(request.notes()),
                    money(request.amount()),
                    // Sempre a partir do primeiro vencimento, para que o dia 31 volte depois de fevereiro.
                    request.dueOn().plusMonths(month),
                    reference.plusMonths(month));
            created.add(payable);
        }
        payables.saveAllAndFlush(created);
        Payable first = created.getFirst();
        Map<String, Object> state = state(first);
        if (months > 1) {
            state.put("months", months);
        }
        record("payable.created", first, AuditChanges.created(state));
        return respond(first);
    }

    @Transactional
    public PayableDtos.Response update(UUID id, PayableDtos.UpdateRequest request) {
        Payable payable = requireForChange(id);
        payable.requireVersion(request.version());
        if (!request.categoryId().equals(payable.getCategoryId())) {
            requireActiveCategory(request.categoryId());
        }
        if (!Objects.equals(request.supplierId(), payable.getSupplierId())) {
            requireActiveSupplier(request.supplierId());
        }
        Map<String, Object> before = state(payable);
        payable.update(
                request.categoryId(),
                request.supplierId(),
                request.description().strip(),
                optional(request.notes()),
                money(request.amount()),
                request.dueOn(),
                YearMonth.parse(request.referenceMonth()));
        payables.flush();
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(payable));
        if (!changes.isEmpty()) {
            record("payable.updated", payable, changes);
        }
        return respond(payable);
    }

    @Transactional
    public PayableDtos.Response pay(UUID id, PayableDtos.PaymentRequest request) {
        Payable payable = requireForChange(id);
        UnitSummary unit = units.findByIds(List.of(payable.getUnitId())).getFirst();
        if (request.paidOn().isAfter(CardReceivableService.today(unit))) {
            throw ApiException.invalid("O dia do pagamento não pode estar no futuro.");
        }
        PayablePayment payment = new PayablePayment(
                request.method(),
                money(request.amount()),
                request.paidOn(),
                CurrentUser.id().orElseThrow());
        payable.pay(payment);
        payables.flush();
        record("payable.paid", payable, AuditChanges.created(Map.of("amount", payment.getAmount())));
        return respond(payable);
    }

    @Transactional
    public PayableDtos.Response reversePayment(UUID id, PayableDtos.ReversalRequest request) {
        Payable payable = requireForChange(id);
        PayablePayment payment =
                payable.reversePayment(request.reason().strip(), CurrentUser.id().orElseThrow());
        payables.flush();
        record("payable.payment_reversed", payable, AuditChanges.created(Map.of("amount", payment.getAmount())));
        return respond(payable);
    }

    @Transactional
    public PayableDtos.Response cancel(UUID id, PayableDtos.CancellationRequest request) {
        Payable payable = requireForChange(id);
        List<Payable> cancelled = new ArrayList<>(List.of(payable));
        if (request.includeFollowing() && payable.getSeriesId() != null) {
            cancelled.addAll(payables.findFollowingForChange(payable.getSeriesId(), payable.getSeriesPosition()));
        }
        cancelled.forEach(each -> each.cancel(request.reason().strip()));
        payables.flush();
        for (Payable each : cancelled) {
            record("payable.cancelled", each, AuditChanges.created(Map.of("amount", each.getAmount())));
        }
        return respond(payable);
    }

    private void requireActiveCategory(UUID id) {
        if (categories.findById(id).filter(ExpenseCategory::isActive).isEmpty()) {
            throw ApiException.invalid("Escolha uma categoria ativa.");
        }
    }

    private void requireActiveSupplier(UUID id) {
        if (id != null && suppliers.findById(id).filter(Supplier::isActive).isEmpty()) {
            throw ApiException.invalid("Escolha um fornecedor ativo.");
        }
    }

    private Payable requireForChange(UUID id) {
        return requireInScope(payables.findForChange(id));
    }

    private static Payable requireInScope(Optional<Payable> payable) {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        return payable.filter(found -> scope.includes(found.getUnitId()))
                .orElseThrow(() -> ApiException.notFound("Conta a pagar não encontrada."));
    }

    private PayableDtos.Response respond(Payable payable) {
        return mapper.toResponses(List.of(payable)).get(payable.getId());
    }

    private void record(String action, Payable payable, Map<String, AuditEntry.Change> changes) {
        audit.record(new AuditEntry(action, ENTITY_TYPE, payable.getId(), payable.getUnitId(), changes));
    }

    /** Sem o fornecedor nem as observações, que podem falar de uma pessoa, porque a auditoria não se apaga. */
    private Map<String, Object> state(Payable payable) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put(
                "category",
                categories.findById(payable.getCategoryId()).orElseThrow().getName());
        state.put("description", payable.getDescription());
        state.put("amount", payable.getAmount());
        state.put("dueOn", payable.getDueOn());
        state.put("referenceMonth", payable.getReferenceMonth().toString());
        return state;
    }

    static String optional(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    /** A validação do pedido já garante no máximo duas casas. */
    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }
}
