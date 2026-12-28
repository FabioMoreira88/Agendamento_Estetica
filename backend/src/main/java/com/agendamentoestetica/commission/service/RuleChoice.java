package com.agendamentoestetica.commission.service;

import com.agendamentoestetica.catalog.ServiceCommission;
import com.agendamentoestetica.commission.dto.AppliedRule;
import com.agendamentoestetica.commission.entity.CommissionRule;
import com.agendamentoestetica.commission.enums.CommissionSource;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Escolhe a regra de um serviço: campanha, profissional com serviço, profissional, serviço e categoria, nesta ordem.
 * Entre campanhas, vence a mais específica, na mesma ordem. Se ainda houver empate, vence a da unidade e depois a mais
 * nova.
 */
final class RuleChoice {

    private static final Comparator<CommissionRule> PRIORITY = Comparator.comparing(CommissionRule::isCampaign)
            .thenComparing(RuleChoice::precision)
            .thenComparing(rule -> rule.getUnitId() != null)
            .thenComparing(CommissionRule::getCreatedAt)
            .thenComparing(CommissionRule::getId);

    private RuleChoice() {}

    /** @param inForce regras que valem na unidade e no dia */
    static Optional<AppliedRule> choose(List<CommissionRule> inForce, UUID professionalId, ServiceCommission service) {
        Optional<CommissionRule> best = inForce.stream()
                .filter(rule -> matches(rule.getProfessionalId(), professionalId)
                        && matches(rule.getServiceId(), service.serviceId())
                        && matches(rule.getCategoryId(), service.categoryId()))
                .max(PRIORITY);
        boolean serviceWins = service.type() != null
                && best.map(CommissionRule::getSource)
                        .filter(source -> source.compareTo(CommissionSource.SERVICE) < 0)
                        .isEmpty();
        return serviceWins
                ? Optional.of(new AppliedRule(CommissionSource.SERVICE, null, service.type(), service.value()))
                : best.map(rule -> new AppliedRule(
                        rule.getSource(), rule.getCampaignName(), rule.getType(), rule.getValue()));
    }

    private static boolean matches(UUID target, UUID actual) {
        return target == null || target.equals(actual);
    }

    /** O profissional pesa mais que o serviço, que pesa mais que a categoria. */
    private static int precision(CommissionRule rule) {
        return (rule.getProfessionalId() == null ? 0 : 4)
                + (rule.getServiceId() == null ? 0 : 2)
                + (rule.getCategoryId() == null ? 0 : 1);
    }
}
