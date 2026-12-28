package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.finance.dto.CardDtos;
import com.agendamentoestetica.finance.entity.CardReceivable;
import com.agendamentoestetica.finance.entity.CardSettlement;
import com.agendamentoestetica.finance.enums.CardReceivableStatus;
import com.agendamentoestetica.finance.repository.CardReceivableRepository;
import com.agendamentoestetica.finance.repository.CardSettlementRepository;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitFilters;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Confere os depósitos da operadora com o extrato do banco. */
@Service
public class CardSettlementService {

    private final CardSettlementRepository settlements;
    private final CardReceivableRepository receivables;
    private final UnitDirectory units;
    private final UserDirectory users;
    private final AuditTrail audit;

    public CardSettlementService(
            CardSettlementRepository settlements,
            CardReceivableRepository receivables,
            UnitDirectory units,
            UserDirectory users,
            AuditTrail audit) {
        this.settlements = settlements;
        this.receivables = receivables;
        this.units = units;
        this.users = users;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<CardDtos.SettlementResponse> list(UUID unitId, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(CardReceivableService.MANAGE);
        Specification<CardSettlement> filter = (settlement, query, cb) -> cb.and(
                UnitFilters.inScope(settlement.get("unitId"), scope, cb),
                unitId == null ? cb.conjunction() : cb.equal(settlement.get("unitId"), unitId));
        Page<CardSettlement> found = settlements.findAll(
                filter, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "receivedOn", "id")));
        Map<UUID, CardDtos.SettlementResponse> responses = toResponses(found.getContent());
        return PageResponse.of(found, settlement -> responses.get(settlement.getId()));
    }

    @Transactional
    public CardDtos.SettlementResponse settle(CardDtos.SettlementRequest request) {
        UnitScope scope = CurrentUser.requireScope(CardReceivableService.MANAGE);
        Set<UUID> ids = new HashSet<>(request.receivableIds());
        List<CardReceivable> chosen = receivables.findAllForChange(ids).stream()
                .filter(receivable -> scope.includes(receivable.getUnitId()))
                .toList();
        if (chosen.size() != ids.size()) {
            throw ApiException.notFound("Parcela não encontrada.");
        }
        UUID unitId = chosen.getFirst().getUnitId();
        if (chosen.stream().anyMatch(receivable -> !receivable.getUnitId().equals(unitId))) {
            throw ApiException.invalid("Confira as parcelas de uma unidade por vez.");
        }
        if (chosen.stream().anyMatch(receivable -> receivable.getStatus() != CardReceivableStatus.PENDING)) {
            throw ApiException.conflict("Uma das parcelas já foi conferida ou estornada. Atualize a página.");
        }
        UnitSummary unit = units.findByIds(List.of(unitId)).getFirst();
        if (request.receivedOn().isAfter(CardReceivableService.today(unit))) {
            throw ApiException.invalid("O dia do depósito não pode estar no futuro.");
        }
        BigDecimal expected =
                chosen.stream().map(CardReceivable::getNet).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (expected.signum() < 0) {
            throw ApiException.conflict("Escolha também as parcelas de onde a operadora descontou o estorno.");
        }
        BigDecimal received = request.receivedAmount().setScale(2, RoundingMode.UNNECESSARY);
        boolean matches = received.compareTo(expected) == 0;
        String reason = request.differenceReason() == null || request.differenceReason().isBlank()
                ? null
                : request.differenceReason().strip();
        if (!matches && reason == null) {
            throw ApiException.invalid("O valor não é o esperado. Informe o motivo da diferença.");
        }
        CardSettlement settlement = settlements.saveAndFlush(new CardSettlement(
                unitId,
                request.receivedOn(),
                chosen.size(),
                expected,
                received,
                matches ? null : reason,
                CurrentUser.id().orElseThrow()));
        chosen.forEach(receivable -> receivable.settle(settlement.getId()));
        receivables.flush();
        record("unit.card_deposit_settled", settlement);
        return toResponses(List.of(settlement)).get(settlement.getId());
    }

    /** Solta as parcelas para uma nova conferência. O registro desfeito continua na lista. */
    @Transactional
    public CardDtos.SettlementResponse reverse(UUID id, CardDtos.ReversalRequest request) {
        UnitScope scope = CurrentUser.requireScope(CardReceivableService.MANAGE);
        CardSettlement settlement = settlements
                .findForChange(id)
                .filter(found -> scope.includes(found.getUnitId()))
                .orElseThrow(() -> ApiException.notFound("Conferência não encontrada."));
        settlement.reverse(request.reason().strip(), CurrentUser.id().orElseThrow());
        receivables.findBySettlementForChange(id).forEach(CardReceivable::release);
        settlements.flush();
        record("unit.card_deposit_reversed", settlement);
        return toResponses(List.of(settlement)).get(id);
    }

    private void record(String action, CardSettlement settlement) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("expectedAmount", settlement.getExpectedAmount());
        values.put("amount", settlement.getReceivedAmount());
        audit.record(new AuditEntry(
                action, "unit", settlement.getUnitId(), settlement.getUnitId(), AuditChanges.created(values)));
    }

    private Map<UUID, CardDtos.SettlementResponse> toResponses(Collection<CardSettlement> found) {
        Map<UUID, UnitSummary> unitsById =
                units.findByIds(found.stream().map(CardSettlement::getUnitId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        // Aceita null na busca, porque nem toda conferência foi desfeita.
        Map<UUID, String> names = new HashMap<>();
        Set<UUID> actors = found.stream()
                .flatMap(settlement -> Stream.of(settlement.getSettledBy(), settlement.getReversedBy()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        for (UserSummary user : users.findByIds(actors)) {
            names.put(user.id(), user.name());
        }
        return found.stream()
                .collect(Collectors.toMap(
                        CardSettlement::getId,
                        settlement -> new CardDtos.SettlementResponse(
                                settlement.getId(),
                                unitsById.get(settlement.getUnitId()),
                                settlement.getReceivedOn(),
                                settlement.getItems(),
                                settlement.getExpectedAmount(),
                                settlement.getReceivedAmount(),
                                settlement.getDifference(),
                                settlement.getDifferenceReason(),
                                settlement.getSettledAt(),
                                names.get(settlement.getSettledBy()),
                                settlement.getReversedAt(),
                                names.get(settlement.getReversedBy()),
                                settlement.getReversalReason())));
    }
}
