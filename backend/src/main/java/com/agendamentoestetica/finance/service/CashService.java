package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.finance.dto.CashDtos;
import com.agendamentoestetica.finance.entity.CashSession;
import com.agendamentoestetica.finance.entity.MoneyMovement;
import com.agendamentoestetica.finance.enums.ManualMovementType;
import com.agendamentoestetica.finance.enums.MovementType;
import com.agendamentoestetica.finance.mapper.CashMapper;
import com.agendamentoestetica.finance.repository.CashSessionRepository;
import com.agendamentoestetica.finance.repository.MoneyMovementRepository;
import com.agendamentoestetica.finance.specification.CashSessionFilter;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.sales.MoneyMoved;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Um caixa por unidade. Dinheiro só entra ou sai com o caixa aberto. */
@Service
public class CashService {

    public static final String ENTITY_TYPE = "cash_session";
    private static final String OPERATE = "cash:operate";

    private final CashSessionRepository sessions;
    private final MoneyMovementRepository movements;
    private final CashMapper mapper;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public CashService(
            CashSessionRepository sessions,
            MoneyMovementRepository movements,
            CashMapper mapper,
            UnitDirectory units,
            AuditTrail audit) {
        this.sessions = sessions;
        this.movements = movements;
        this.mapper = mapper;
        this.units = units;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<CashDtos.Response> list(CashSessionFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(OPERATE);
        Page<CashSession> found = sessions.findAll(
                filter.toSpecification(scope, units.findAll()),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "openedAt", "id")));
        Map<UUID, CashDtos.Response> responses = mapper.toResponses(found.getContent());
        return PageResponse.of(found, session -> responses.get(session.getId()));
    }

    @Transactional(readOnly = true)
    public CashDtos.DetailsResponse get(UUID id) {
        return mapper.toDetails(requireInScope(sessions.findById(id)));
    }

    @Transactional
    public CashDtos.DetailsResponse open(CashDtos.OpenRequest request) {
        UnitScope scope = CurrentUser.requireScope(OPERATE);
        UUID unitId = request.unitId();
        if (!scope.includes(unitId)
                || units.findActive().stream().noneMatch(unit -> unit.id().equals(unitId))) {
            throw ApiException.notFound("Unidade não encontrada.");
        }
        if (sessions.existsByUnitIdAndClosedAtIsNull(unitId)) {
            throw alreadyOpen();
        }
        if (sessions.hasUnjustifiedDifference(unitId)) {
            throw ApiException.conflict("Justifique a diferença do último fechamento antes de abrir o caixa.");
        }
        CashSession session = new CashSession(
                unitId, money(request.openingAmount()), CurrentUser.id().orElseThrow());
        try {
            sessions.saveAndFlush(session);
        } catch (DataIntegrityViolationException ex) {
            // Outra pessoa abriu ao mesmo tempo.
            throw alreadyOpen();
        }
        record("cash.opened", session, Map.of("openingAmount", session.getOpeningAmount()));
        return mapper.toDetails(session);
    }

    @Transactional
    public CashDtos.DetailsResponse move(UUID id, CashDtos.MovementRequest request) {
        CashSession session = requireForChange(id);
        MovementType type = request.type() == ManualMovementType.SUPPLY ? MovementType.SUPPLY : MovementType.WITHDRAWAL;
        BigDecimal value = money(request.amount());
        BigDecimal amount = type == MovementType.SUPPLY ? value : value.negate();
        Optional<MoneyMovement> previous = movements.findByTypeAndSourceId(type, request.requestId());
        if (previous.isPresent()) {
            if (!previous.get().getSessionId().equals(id)
                    || previous.get().getAmount().compareTo(amount) != 0) {
                throw reusedRequest();
            }
            return mapper.toDetails(session);
        }
        session.requireOpen();
        requireCash(session, amount);
        try {
            movements.saveAndFlush(MoneyMovement.manual(
                    session,
                    type,
                    amount,
                    request.requestId(),
                    request.reason().strip(),
                    CurrentUser.id().orElseThrow()));
        } catch (DataIntegrityViolationException ex) {
            throw reusedRequest();
        }
        record(type == MovementType.SUPPLY ? "cash.supplied" : "cash.withdrawn", session, Map.of("amount", value));
        return mapper.toDetails(session);
    }

    /** A diferença só aparece depois de registrada a contagem, que não pode ser refeita. */
    @Transactional
    public CashDtos.DetailsResponse close(UUID id, CashDtos.CloseRequest request) {
        CashSession session = requireForChange(id);
        session.close(
                money(request.countedAmount()), balance(session), CurrentUser.id().orElseThrow());
        sessions.flush();
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("countedAmount", session.getCountedAmount());
        values.put("expectedAmount", session.getExpectedAmount());
        values.put("difference", session.getDifference());
        record("cash.closed", session, values);
        return mapper.toDetails(session);
    }

    @Transactional
    public CashDtos.DetailsResponse justify(UUID id, CashDtos.JustificationRequest request) {
        CashSession session = requireForChange(id);
        session.justify(request.reason().strip(), CurrentUser.id().orElseThrow());
        sessions.flush();
        record("cash.difference_justified", session, Map.of("difference", session.getDifference()));
        return mapper.toDetails(session);
    }

    /** Recusar aqui desfaz também o pagamento ou a devolução, porque a transação é a mesma. */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(MoneyMoved moved) {
        Optional<CashSession> session = sessions.findOpenForChange(moved.unitId());
        if (moved.method() == PaymentMethod.CASH) {
            requireCash(
                    session.orElseThrow(() -> ApiException.conflict(
                            "O caixa desta unidade está fechado. Abra o caixa para receber ou devolver dinheiro.")),
                    moved.amount());
        }
        movements.save(MoneyMovement.from(
                moved,
                session.map(CashSession::getId).orElse(null),
                CurrentUser.id().orElseThrow()));
    }

    private void requireCash(CashSession session, BigDecimal amount) {
        if (amount.signum() < 0 && balance(session).add(amount).signum() < 0) {
            throw ApiException.conflict("Não há dinheiro suficiente no caixa para esta saída.");
        }
    }

    private BigDecimal balance(CashSession session) {
        return session.getOpeningAmount().add(movements.sumCash(session.getId()));
    }

    private CashSession requireForChange(UUID id) {
        return requireInScope(sessions.findForChange(id));
    }

    private static CashSession requireInScope(Optional<CashSession> session) {
        UnitScope scope = CurrentUser.requireScope(OPERATE);
        return session.filter(found -> scope.includes(found.getUnitId()))
                .orElseThrow(() -> ApiException.notFound("Caixa não encontrado."));
    }

    /** A validação do pedido já garante no máximo duas casas. */
    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    private void record(String action, CashSession session, Map<String, Object> values) {
        audit.record(new AuditEntry(
                action, ENTITY_TYPE, session.getId(), session.getUnitId(), AuditChanges.created(values)));
    }

    private static ApiException alreadyOpen() {
        return ApiException.conflict("O caixa desta unidade já está aberto.");
    }

    private static ApiException reusedRequest() {
        return ApiException.conflict("Este pedido já foi usado com outros valores.");
    }
}
