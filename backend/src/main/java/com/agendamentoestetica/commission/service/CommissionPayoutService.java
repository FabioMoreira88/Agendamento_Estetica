package com.agendamentoestetica.commission.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.commission.dto.CommissionDtos;
import com.agendamentoestetica.commission.entity.Commission;
import com.agendamentoestetica.commission.entity.CommissionPayout;
import com.agendamentoestetica.commission.entity.PayoutItem;
import com.agendamentoestetica.commission.mapper.CommissionMapper;
import com.agendamentoestetica.commission.repository.CommissionPayoutRepository;
import com.agendamentoestetica.commission.repository.CommissionRepository;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Paga de uma vez tudo o que um profissional tem a receber em uma unidade até um dia. */
@Service
public class CommissionPayoutService {

    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "paidOn", "id");

    private final CommissionPayoutRepository payouts;
    private final CommissionRepository commissions;
    private final CommissionCalculation calculation;
    private final CommissionAccess access;
    private final CommissionMapper mapper;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public CommissionPayoutService(
            CommissionPayoutRepository payouts,
            CommissionRepository commissions,
            CommissionCalculation calculation,
            CommissionAccess access,
            CommissionMapper mapper,
            UnitDirectory units,
            AuditTrail audit) {
        this.payouts = payouts;
        this.commissions = commissions;
        this.calculation = calculation;
        this.access = access;
        this.mapper = mapper;
        this.units = units;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<CommissionDtos.PayoutResponse> list(UUID unitId, UUID professionalId, int page, int size) {
        Specification<CommissionPayout> filter = access.reach().<CommissionPayout>toSpecification()
                .and((payout, query, cb) -> cb.and(
                        unitId == null ? cb.conjunction() : cb.equal(payout.get("unitId"), unitId),
                        professionalId == null
                                ? cb.conjunction()
                                : cb.equal(payout.get("professionalId"), professionalId)));
        Page<CommissionPayout> found = payouts.findAll(filter, PageRequest.of(page, size, NEWEST));
        Map<UUID, CommissionDtos.PayoutResponse> responses = mapper.toPayouts(found.getContent());
        return PageResponse.of(found, payout -> responses.get(payout.getId()));
    }

    @Transactional(readOnly = true)
    public CommissionDtos.PayoutDetailsResponse get(UUID id) {
        CommissionAccess.Reach reach = access.reach();
        CommissionPayout payout = payouts.findById(id)
                .filter(found -> reach.sees(found.getUnitId(), found.getProfessionalId()))
                .orElseThrow(CommissionPayoutService::notFound);
        Map<UUID, BigDecimal> amounts = amounts(payout);
        return new CommissionDtos.PayoutDetailsResponse(
                respond(payout),
                commissions.findAllById(amounts.keySet()).stream()
                        .sorted(Comparator.comparing(Commission::getPerformedOn).thenComparing(Commission::getId))
                        .map(commission -> new CommissionDtos.PayoutItemResponse(
                                commission.getAppointmentId(),
                                commission.getDescription(),
                                commission.getPerformedOn(),
                                amounts.get(commission.getId())))
                        .toList());
    }

    @Transactional
    public CommissionDtos.PayoutResponse pay(CommissionDtos.PayoutRequest request) {
        UnitScope scope = CurrentUser.requireScope(CommissionAccess.MANAGE);
        if (!scope.includes(request.unitId())
                || units.findByIds(List.of(request.unitId())).isEmpty()) {
            throw ApiException.notFound("Unidade não encontrada.");
        }
        LocalDate today = LocalDate.now(calculation.zoneOf(request.unitId()));
        if (request.until().isAfter(today) || request.paidOn().isAfter(today)) {
            throw ApiException.invalid("As datas não podem estar no futuro.");
        }
        List<Commission> payable =
                commissions.findPayableForChange(request.unitId(), request.professionalId(), request.until());
        BigDecimal total = payable.stream().map(Commission::getPayable).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(request.expectedAmount()) != 0) {
            throw ApiException.conflict("O valor a pagar mudou. Atualize a página e confira de novo.");
        }
        CommissionPayout payout = payouts.saveAndFlush(new CommissionPayout(
                request.unitId(),
                request.professionalId(),
                request.until(),
                request.paidOn(),
                payable.stream()
                        .map(commission -> new PayoutItem(commission.getId(), commission.getPayable()))
                        .collect(Collectors.toSet()),
                request.note() == null || request.note().isBlank() ? null : request.note().strip(),
                CurrentUser.id().orElseThrow()));
        payable.forEach(commission -> commission.pay(commission.getPayable()));
        record("professional.commission_paid", payout);
        return respond(payout);
    }

    /** Devolve as comissões à lista. O registro desfeito continua no histórico. */
    @Transactional
    public CommissionDtos.PayoutResponse reverse(UUID id, CommissionDtos.ReversalRequest request) {
        UnitScope scope = CurrentUser.requireScope(CommissionAccess.MANAGE);
        CommissionPayout payout = payouts.findForChange(id)
                .filter(found -> scope.includes(found.getUnitId()))
                .orElseThrow(CommissionPayoutService::notFound);
        payout.reverse(request.reason().strip(), CurrentUser.id().orElseThrow());
        Map<UUID, BigDecimal> amounts = amounts(payout);
        for (Commission commission : commissions.findAllForChange(amounts.keySet())) {
            commission.undoPayment(amounts.get(commission.getId()));
        }
        payouts.flush();
        record("professional.commission_payment_reversed", payout);
        return respond(payout);
    }

    private static Map<UUID, BigDecimal> amounts(CommissionPayout payout) {
        return payout.getItems().stream().collect(Collectors.toMap(PayoutItem::commissionId, PayoutItem::amount));
    }

    private CommissionDtos.PayoutResponse respond(CommissionPayout payout) {
        return mapper.toPayouts(List.of(payout)).get(payout.getId());
    }

    private void record(String action, CommissionPayout payout) {
        audit.record(new AuditEntry(
                action,
                "professional",
                payout.getProfessionalId(),
                payout.getUnitId(),
                AuditChanges.created(Map.of("amount", payout.getAmount()))));
    }

    private static ApiException notFound() {
        return ApiException.notFound("Pagamento não encontrado.");
    }
}
