package com.agendamentoestetica.commission.service;

import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceCommission;
import com.agendamentoestetica.commission.dto.AppliedRule;
import com.agendamentoestetica.commission.entity.Commission;
import com.agendamentoestetica.commission.entity.CommissionRule;
import com.agendamentoestetica.commission.repository.CommissionRepository;
import com.agendamentoestetica.commission.repository.CommissionRuleRepository;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.packages.ChargedSession;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.professional.enums.ProfessionalBond;
import com.agendamentoestetica.sales.ChargedSale;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Gera as comissões na conclusão do atendimento e as mantém de acordo com a conta. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class CommissionCalculation {

    private final CommissionRepository commissions;
    private final CommissionRuleRepository rules;
    private final ServiceCatalog catalog;
    private final ProfessionalDirectory professionals;
    private final UnitDirectory units;

    public CommissionCalculation(
            CommissionRepository commissions,
            CommissionRuleRepository rules,
            ServiceCatalog catalog,
            ProfessionalDirectory professionals,
            UnitDirectory units) {
        this.commissions = commissions;
        this.rules = rules;
        this.catalog = catalog;
        this.professionals = professionals;
        this.units = units;
    }

    /** @param startsAt quando o atendimento estava marcado, que define o dia da regra */
    public void generate(ChargedSale sale, Instant startsAt) {
        LocalDate day = LocalDate.ofInstant(startsAt, zoneOf(sale.unitId()));
        Map<UUID, ProfessionalBond> bonds = professionals.findBonds(sale.services().stream()
                .map(ChargedSale.ChargedService::professionalId)
                .collect(Collectors.toSet()));
        RulesOfTheDay choice = rulesOf(
                sale.unitId(),
                day,
                sale.services().stream()
                        .map(ChargedSale.ChargedService::serviceId)
                        .collect(Collectors.toSet()));
        commissions.saveAll(sale.services().stream()
                .map(service -> new Commission(
                        sale,
                        service,
                        day,
                        bonds.get(service.professionalId()),
                        choice.choose(service.professionalId(), service.serviceId()).orElse(null)))
                .toList());
    }

    /** @param startsAt quando o atendimento estava marcado, que define o dia da regra */
    public void generate(List<ChargedSession> sessions, Instant startsAt) {
        if (sessions.isEmpty()) {
            return;
        }
        UUID unitId = sessions.getFirst().unitId();
        LocalDate day = LocalDate.ofInstant(startsAt, zoneOf(unitId));
        Map<UUID, ProfessionalBond> bonds = professionals.findBonds(
                sessions.stream().map(ChargedSession::professionalId).collect(Collectors.toSet()));
        RulesOfTheDay choice = rulesOf(
                unitId, day, sessions.stream().map(ChargedSession::serviceId).collect(Collectors.toSet()));
        commissions.saveAll(sessions.stream()
                .map(session -> new Commission(
                        session,
                        day,
                        bonds.get(session.professionalId()),
                        choice.choose(session.professionalId(), session.serviceId()).orElse(null)))
                .toList());
    }

    public void update(List<ChargedSession> sessions) {
        Map<UUID, ChargedSession> byId =
                sessions.stream().collect(Collectors.toMap(ChargedSession::id, Function.identity()));
        for (Commission commission : commissions.findBySessionsForChange(byId.keySet())) {
            ChargedSession session = byId.get(commission.getPackageSessionId());
            commission.updateSale(session.value(), session.packageTotal(), session.packagePaid());
        }
    }

    public void update(ChargedSale sale) {
        Map<UUID, ChargedSale.ChargedService> services = sale.services().stream()
                .collect(Collectors.toMap(ChargedSale.ChargedService::itemId, Function.identity()));
        for (Commission commission : commissions.findBySaleItemsForChange(services.keySet())) {
            commission.updateSale(services.get(commission.getSaleItemId()).price(), sale.total(), sale.paid());
        }
    }

    /** Usa as regras cadastradas hoje, com as campanhas do dia de cada atendimento. */
    public int applyMissingRules(Collection<Commission> withoutRule) {
        int applied = 0;
        Map<LocalDate, List<Commission>> byDay =
                withoutRule.stream().collect(Collectors.groupingBy(Commission::getPerformedOn));
        for (Map.Entry<LocalDate, List<Commission>> day : byDay.entrySet()) {
            RulesOfTheDay choice = rulesOf(
                    day.getValue().getFirst().getUnitId(),
                    day.getKey(),
                    day.getValue().stream().map(Commission::getServiceId).collect(Collectors.toSet()));
            for (Commission commission : day.getValue()) {
                Optional<AppliedRule> rule = choice.choose(commission.getProfessionalId(), commission.getServiceId());
                rule.ifPresent(commission::applyRule);
                applied += rule.isPresent() ? 1 : 0;
            }
        }
        return applied;
    }

    ZoneId zoneOf(UUID unitId) {
        UnitSummary unit = units.findByIds(List.of(unitId)).getFirst();
        return ZoneId.of(unit.timeZone());
    }

    private RulesOfTheDay rulesOf(UUID unitId, LocalDate day, Set<UUID> serviceIds) {
        Map<UUID, ServiceCommission> services = catalog.findCommissions(serviceIds).stream()
                .collect(Collectors.toMap(ServiceCommission::serviceId, Function.identity()));
        List<CommissionRule> inForce = rules.findInForce(unitId, day);
        return (professionalId, serviceId) -> RuleChoice.choose(inForce, professionalId, services.get(serviceId));
    }

    @FunctionalInterface
    private interface RulesOfTheDay {
        Optional<AppliedRule> choose(UUID professionalId, UUID serviceId);
    }
}
