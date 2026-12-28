package com.agendamentoestetica.commission.service;

import com.agendamentoestetica.commission.dto.CommissionDtos;
import com.agendamentoestetica.commission.entity.Commission;
import com.agendamentoestetica.commission.mapper.CommissionMapper;
import com.agendamentoestetica.commission.repository.CommissionRepository;
import com.agendamentoestetica.commission.specification.CommissionFilter;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommissionService {

    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "performedOn", "id");

    private final CommissionRepository commissions;
    private final CommissionCalculation calculation;
    private final CommissionAccess access;
    private final CommissionMapper mapper;
    private final UnitDirectory units;

    public CommissionService(
            CommissionRepository commissions,
            CommissionCalculation calculation,
            CommissionAccess access,
            CommissionMapper mapper,
            UnitDirectory units) {
        this.commissions = commissions;
        this.calculation = calculation;
        this.access = access;
        this.mapper = mapper;
        this.units = units;
    }

    @Transactional(readOnly = true)
    public PageResponse<CommissionDtos.Response> list(CommissionFilter filter, int page, int size) {
        Page<Commission> found =
                commissions.findAll(filter.toSpecification(access.reach()), PageRequest.of(page, size, NEWEST));
        Map<UUID, CommissionDtos.Response> responses = mapper.toResponses(found.getContent());
        return PageResponse.of(found, commission -> responses.get(commission.getId()));
    }

    /** Só quem tem algo a receber, a esperar ou sem regra. */
    @Transactional(readOnly = true)
    public List<CommissionDtos.TotalsResponse> summarize(UUID unitId, LocalDate until) {
        CommissionAccess.Reach reach = access.reach();
        List<UUID> unitIds = units.findAll().stream()
                .map(UnitSummary::id)
                .filter(id -> unitId == null || unitId.equals(id))
                .toList();
        return mapper.toTotals(commissions.sumOpen(unitIds, until).stream()
                .filter(total -> reach.sees(total.unitId(), total.professionalId()))
                .toList());
    }

    /** Dá uma regra a quem ficou sem, depois que ela é cadastrada. */
    @Transactional
    public CommissionDtos.ApplyRulesResponse applyRules(UUID unitId) {
        if (!CurrentUser.requireScope(CommissionAccess.MANAGE).includes(unitId)
                || units.findByIds(List.of(unitId)).isEmpty()) {
            throw ApiException.notFound("Unidade não encontrada.");
        }
        List<Commission> withoutRule = commissions.findWithoutRuleForChange(unitId);
        int applied = calculation.applyMissingRules(withoutRule);
        return new CommissionDtos.ApplyRulesResponse(applied, withoutRule.size() - applied);
    }
}
