package com.agendamentoestetica.finance.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.finance.dto.CashFlowDtos;
import com.agendamentoestetica.finance.entity.OpeningBalance;
import com.agendamentoestetica.finance.repository.OpeningBalanceRepository;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saldo inicial de cada unidade, informado por quem confere o banco e o cofre. */
@Service
public class OpeningBalanceService {

    private final OpeningBalanceRepository balances;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public OpeningBalanceService(OpeningBalanceRepository balances, UnitDirectory units, AuditTrail audit) {
        this.balances = balances;
        this.units = units;
        this.audit = audit;
    }

    /** As unidades ativas ao alcance de quem consulta, com ou sem saldo. */
    @Transactional(readOnly = true)
    public List<CashFlowDtos.OpeningBalanceResponse> list() {
        UnitScope scope = CurrentUser.requireScope(CashFlowService.MANAGE);
        List<UnitSummary> visible = units.findActive().stream()
                .filter(unit -> scope.includes(unit.id()))
                .toList();
        Map<UUID, OpeningBalance> byUnit =
                balances.findAllById(visible.stream().map(UnitSummary::id).toList()).stream()
                        .collect(Collectors.toMap(OpeningBalance::getUnitId, Function.identity()));
        return visible.stream()
                .map(unit -> toResponse(unit, byUnit.get(unit.id())))
                .toList();
    }

    @Transactional
    public CashFlowDtos.OpeningBalanceResponse change(UUID unitId, CashFlowDtos.OpeningBalanceRequest request) {
        UnitSummary unit = units.findByIds(List.of(unitId)).stream()
                .filter(found -> CurrentUser.requireScope(CashFlowService.MANAGE).includes(found.id()))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Unidade não encontrada."));
        if (request.asOf().isAfter(CardReceivableService.today(unit))) {
            throw ApiException.invalid("O dia do saldo não pode estar no futuro.");
        }
        OpeningBalance balance = balances.findById(unitId).orElseGet(() -> new OpeningBalance(unitId));
        Map<String, Object> before = state(balance);
        balance.change(request.amount().setScale(2, RoundingMode.UNNECESSARY), request.asOf());
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(balance));
        if (!changes.isEmpty()) {
            balances.saveAndFlush(balance);
            audit.record(new AuditEntry("unit.opening_balance_changed", "unit", unitId, unitId, changes));
        }
        return toResponse(unit, balance);
    }

    private static Map<String, Object> state(OpeningBalance balance) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("amount", balance.getAmount());
        state.put("asOf", balance.getAsOf());
        return state;
    }

    private static CashFlowDtos.OpeningBalanceResponse toResponse(UnitSummary unit, OpeningBalance balance) {
        return new CashFlowDtos.OpeningBalanceResponse(
                unit, balance == null ? null : balance.getAmount(), balance == null ? null : balance.getAsOf());
    }
}
