package com.agendamentoestetica.commission.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.enums.CommissionType;
import com.agendamentoestetica.commission.dto.CommissionDtos;
import com.agendamentoestetica.commission.entity.CommissionRule;
import com.agendamentoestetica.commission.mapper.CommissionMapper;
import com.agendamentoestetica.commission.repository.CommissionRuleRepository;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitFilters;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cada comissão guarda uma cópia da regra, então mudar ou apagar uma regra só vale para os próximos atendimentos. */
@Service
public class CommissionRuleService {

    static final String ENTITY_TYPE = "commission_rule";
    private static final BigDecimal MAX_PERCENT = BigDecimal.valueOf(100);

    private final CommissionRuleRepository rules;
    private final CommissionMapper mapper;
    private final UnitDirectory units;
    private final ProfessionalDirectory professionals;
    private final ServiceCatalog catalog;
    private final AuditTrail audit;

    public CommissionRuleService(
            CommissionRuleRepository rules,
            CommissionMapper mapper,
            UnitDirectory units,
            ProfessionalDirectory professionals,
            ServiceCatalog catalog,
            AuditTrail audit) {
        this.rules = rules;
        this.mapper = mapper;
        this.units = units;
        this.professionals = professionals;
        this.catalog = catalog;
        this.audit = audit;
    }

    /** Inclui as regras gerais, porque elas também valem na unidade de quem consulta. */
    @Transactional(readOnly = true)
    public PageResponse<CommissionDtos.RuleResponse> list(UUID professionalId, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(CommissionAccess.MANAGE);
        Specification<CommissionRule> filter = (rule, query, cb) -> cb.and(
                cb.or(cb.isNull(rule.get("unitId")), UnitFilters.inScope(rule.get("unitId"), scope, cb)),
                professionalId == null
                        ? cb.conjunction()
                        : cb.equal(rule.get("professionalId"), professionalId));
        Page<CommissionRule> found =
                rules.findAll(filter, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        Map<UUID, CommissionDtos.RuleResponse> responses = mapper.toRules(found.getContent());
        return PageResponse.of(found, rule -> responses.get(rule.getId()));
    }

    @Transactional
    public CommissionDtos.RuleResponse create(CommissionDtos.CreateRuleRequest request) {
        requireScope(request.unitId());
        requireTarget(request);
        requireKnown(request);
        CommissionRule rule = new CommissionRule(
                request.unitId(), request.professionalId(), request.serviceId(), request.categoryId());
        change(rule, request.campaign(), request.type(), request.value());
        try {
            rules.saveAndFlush(rule);
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflict("Já existe uma regra igual. Mude o valor dela.");
        }
        record("commission_rule.created", rule, AuditChanges.created(state(rule)));
        return respond(rule);
    }

    @Transactional
    public CommissionDtos.RuleResponse update(UUID id, CommissionDtos.UpdateRuleRequest request) {
        CommissionRule rule = require(id);
        rule.requireVersion(request.version());
        if (rule.isCampaign() != (request.campaign() != null)) {
            throw ApiException.invalid("Uma regra comum não vira campanha, nem o contrário. Crie outra regra.");
        }
        Map<String, Object> before = state(rule);
        change(rule, request.campaign(), request.type(), request.value());
        rules.flush();
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(rule));
        if (!changes.isEmpty()) {
            record("commission_rule.updated", rule, changes);
        }
        return respond(rule);
    }

    @Transactional
    public void delete(UUID id) {
        CommissionRule rule = require(id);
        rules.delete(rule);
        Map<String, Object> before = state(rule);
        Map<String, Object> after = new LinkedHashMap<>();
        before.keySet().forEach(field -> after.put(field, null));
        record("commission_rule.deleted", rule, AuditChanges.between(before, after));
    }

    private static void change(
            CommissionRule rule, CommissionDtos.Campaign campaign, CommissionType type, BigDecimal value) {
        if (type == CommissionType.PERCENT && value.compareTo(MAX_PERCENT) > 0) {
            throw ApiException.invalid("A porcentagem vai até 100.");
        }
        if (campaign != null) {
            if (campaign.endsOn().isBefore(campaign.startsOn())) {
                throw ApiException.invalid("O fim da campanha não pode ser antes do início.");
            }
            rule.setCampaign(campaign.name().strip(), campaign.startsOn(), campaign.endsOn());
        }
        rule.setRate(type, value.setScale(2, RoundingMode.UNNECESSARY));
    }

    private static void requireTarget(CommissionDtos.CreateRuleRequest request) {
        boolean professional = request.professionalId() != null;
        boolean service = request.serviceId() != null;
        boolean category = request.categoryId() != null;
        if (request.campaign() != null) {
            if (service && category) {
                throw ApiException.invalid("Escolha um serviço ou uma categoria para a campanha, não os dois.");
            }
        } else if (professional ? category : service || !category) {
            throw ApiException.invalid(
                    "Escolha um profissional, com ou sem um serviço, ou uma categoria. A comissão de um serviço "
                            + "sozinho fica no cadastro dele.");
        }
    }

    private void requireKnown(CommissionDtos.CreateRuleRequest request) {
        if (request.unitId() != null && units.findByIds(List.of(request.unitId())).isEmpty()) {
            throw ApiException.invalid("Escolha uma unidade cadastrada.");
        }
        if (request.professionalId() != null
                && professionals.findNames(List.of(request.professionalId())).isEmpty()) {
            throw ApiException.invalid("Escolha um profissional cadastrado.");
        }
        if (request.serviceId() != null
                && catalog.findByIds(List.of(request.serviceId())).isEmpty()) {
            throw ApiException.invalid("Escolha um serviço cadastrado.");
        }
        if (request.categoryId() != null
                && catalog.findCategoryNames(List.of(request.categoryId())).isEmpty()) {
            throw ApiException.invalid("Escolha uma categoria cadastrada.");
        }
    }

    private CommissionRule require(UUID id) {
        CommissionRule rule =
                rules.findById(id).orElseThrow(() -> ApiException.notFound("Regra de comissão não encontrada."));
        requireScope(rule.getUnitId());
        return rule;
    }

    /** Uma regra geral muda o que se paga em todas as unidades, então exige a permissão em todas. */
    private static void requireScope(UUID unitId) {
        if (!CurrentUser.requireScope(CommissionAccess.MANAGE).includes(unitId)) {
            throw ApiException.forbidden(
                    unitId == null
                            ? "Só quem gerencia todas as unidades pode mudar uma regra geral. Escolha uma unidade."
                            : "Você não tem permissão nesta unidade.");
        }
    }

    private CommissionDtos.RuleResponse respond(CommissionRule rule) {
        return mapper.toRules(List.of(rule)).get(rule.getId());
    }

    private void record(String action, CommissionRule rule, Map<String, AuditEntry.Change> changes) {
        audit.record(new AuditEntry(action, ENTITY_TYPE, rule.getId(), rule.getUnitId(), changes));
    }

    private static Map<String, Object> state(CommissionRule rule) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("commissionSource", rule.getSource());
        state.put("commissionType", rule.getType());
        state.put("commissionValue", rule.getValue());
        state.put("startsOn", rule.getStartsOn());
        state.put("endsOn", rule.getEndsOn());
        return state;
    }
}
