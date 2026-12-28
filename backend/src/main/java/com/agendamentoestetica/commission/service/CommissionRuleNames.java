package com.agendamentoestetica.commission.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.commission.dto.CommissionDtos;
import com.agendamentoestetica.commission.mapper.CommissionMapper;
import com.agendamentoestetica.commission.repository.CommissionRuleRepository;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/** O nome da campanha ou de quem a regra alcança. */
@Component
public class CommissionRuleNames implements EntityNames {

    private final CommissionRuleRepository rules;
    private final CommissionMapper mapper;

    public CommissionRuleNames(CommissionRuleRepository rules, CommissionMapper mapper) {
        this.rules = rules;
        this.mapper = mapper;
    }

    @Override
    public String entityType() {
        return CommissionRuleService.ENTITY_TYPE;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return mapper.toRules(rules.findAllById(ids)).values().stream()
                .collect(Collectors.toMap(CommissionDtos.RuleResponse::id, CommissionRuleNames::name));
    }

    private static String name(CommissionDtos.RuleResponse rule) {
        return rule.campaign() != null
                ? rule.campaign().name()
                : Stream.of(rule.professional(), rule.service(), rule.category())
                        .filter(Objects::nonNull)
                        .map(CommissionDtos.Reference::name)
                        .collect(Collectors.joining(", "));
    }
}
