package com.agendamentoestetica.sales.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.dto.DepositDtos;
import com.agendamentoestetica.sales.entity.DepositPolicy;
import com.agendamentoestetica.sales.repository.DepositPolicyRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Regra de cancelamento de cada unidade. Mudar a regra não altera os sinais já recebidos. */
@Service
public class DepositPolicyService {

    private static final String REGISTER = "payment:register";
    private static final String MANAGE = "deposit-policy:manage";

    private final DepositPolicyRepository policies;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public DepositPolicyService(DepositPolicyRepository policies, UnitDirectory units, AuditTrail audit) {
        this.policies = policies;
        this.units = units;
        this.audit = audit;
    }

    /** Quem recebe o sinal também vê a regra, para avisar o cliente. */
    @Transactional(readOnly = true)
    public List<DepositDtos.PolicyResponse> list() {
        UnitScope manage = CurrentUser.scopeOf(MANAGE);
        UnitScope scope = manage.isEmpty() ? CurrentUser.requireScope(REGISTER) : manage;
        Map<UUID, Integer> hours = policies.findAll().stream()
                .collect(Collectors.toMap(DepositPolicy::getUnitId, DepositPolicy::getNoticeHours));
        return units.findActive().stream()
                .filter(unit -> scope.includes(unit.id()))
                .map(unit -> new DepositDtos.PolicyResponse(
                        unit, hours.getOrDefault(unit.id(), DepositPolicy.DEFAULT_NOTICE_HOURS)))
                .toList();
    }

    @Transactional
    public DepositDtos.PolicyResponse change(UUID unitId, DepositDtos.PolicyRequest request) {
        UnitScope scope = CurrentUser.requireScope(MANAGE);
        UnitSummary unit = units.findByIds(List.of(unitId)).stream()
                .filter(found -> scope.includes(found.id()))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Unidade não encontrada."));
        int before = policies.findById(unitId)
                .map(DepositPolicy::getNoticeHours)
                .orElse(DepositPolicy.DEFAULT_NOTICE_HOURS);
        int after = request.noticeHours();
        if (before != after) {
            policies.save(new DepositPolicy(unitId, after));
            audit.record(new AuditEntry(
                    "unit.deposit_policy_changed",
                    "unit",
                    unitId,
                    unitId,
                    AuditChanges.between(Map.of("noticeHours", before), Map.of("noticeHours", after))));
        }
        return new DepositDtos.PolicyResponse(unit, after);
    }
}
