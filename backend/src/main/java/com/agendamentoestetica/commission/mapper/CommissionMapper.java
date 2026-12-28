package com.agendamentoestetica.commission.mapper;

import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.commission.dto.CommissionDtos;
import com.agendamentoestetica.commission.entity.Commission;
import com.agendamentoestetica.commission.entity.CommissionPayout;
import com.agendamentoestetica.commission.entity.CommissionRule;
import com.agendamentoestetica.commission.repository.CommissionRepository.ProfessionalTotal;
import com.agendamentoestetica.commission.service.CommissionAccess;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Busca os nomes de todos de uma vez, para não consultar o banco a cada registro. */
@Component
public class CommissionMapper {

    private final UnitDirectory units;
    private final ProfessionalDirectory professionals;
    private final ServiceCatalog catalog;
    private final UserDirectory users;

    public CommissionMapper(
            UnitDirectory units, ProfessionalDirectory professionals, ServiceCatalog catalog, UserDirectory users) {
        this.units = units;
        this.professionals = professionals;
        this.catalog = catalog;
        this.users = users;
    }

    public Map<UUID, CommissionDtos.RuleResponse> toRules(List<CommissionRule> rules) {
        Map<UUID, UnitSummary> unitsById = units(rules, CommissionRule::getUnitId);
        Map<UUID, String> people = professionals.findNames(ids(rules, CommissionRule::getProfessionalId));
        Map<UUID, String> categories = catalog.findCategoryNames(ids(rules, CommissionRule::getCategoryId));
        Map<UUID, String> services = catalog.findByIds(ids(rules, CommissionRule::getServiceId)).stream()
                .collect(Collectors.toMap(ServiceSummary::id, ServiceSummary::name));
        UnitScope scope = CurrentUser.scopeOf(CommissionAccess.MANAGE);
        return rules.stream()
                .collect(Collectors.toMap(
                        CommissionRule::getId,
                        rule -> new CommissionDtos.RuleResponse(
                                rule.getId(),
                                rule.getSource(),
                                rule.getUnitId() == null ? null : unitsById.get(rule.getUnitId()),
                                rule.isCampaign()
                                        ? new CommissionDtos.Campaign(
                                                rule.getCampaignName(), rule.getStartsOn(), rule.getEndsOn())
                                        : null,
                                reference(rule.getProfessionalId(), people),
                                reference(rule.getServiceId(), services),
                                reference(rule.getCategoryId(), categories),
                                rule.getType(),
                                rule.getValue(),
                                scope.includes(rule.getUnitId()),
                                rule.getVersion())));
    }

    public Map<UUID, CommissionDtos.Response> toResponses(List<Commission> commissions) {
        Map<UUID, UnitSummary> unitsById = units(commissions, Commission::getUnitId);
        Map<UUID, String> people = professionals.findNames(ids(commissions, Commission::getProfessionalId));
        return commissions.stream()
                .collect(Collectors.toMap(
                        Commission::getId,
                        commission -> new CommissionDtos.Response(
                                commission.getId(),
                                unitsById.get(commission.getUnitId()),
                                reference(commission.getProfessionalId(), people),
                                commission.getAppointmentId(),
                                commission.getDescription(),
                                commission.getPerformedOn(),
                                commission.getBond(),
                                commission.getSource(),
                                commission.getCampaignName(),
                                commission.getType(),
                                commission.getValue(),
                                commission.getBase(),
                                commission.getAmount(),
                                commission.getPaidOut(),
                                commission.getPayable(),
                                commission.getWaiting(),
                                commission.getStatus())));
    }

    public List<CommissionDtos.TotalsResponse> toTotals(List<ProfessionalTotal> totals) {
        Map<UUID, UnitSummary> unitsById = units(totals, ProfessionalTotal::unitId);
        Map<UUID, String> people = professionals.findNames(ids(totals, ProfessionalTotal::professionalId));
        return totals.stream()
                .map(total -> new CommissionDtos.TotalsResponse(
                        unitsById.get(total.unitId()),
                        reference(total.professionalId(), people),
                        total.payable(),
                        total.waiting(),
                        total.withoutRule()))
                .sorted(Comparator.comparing((CommissionDtos.TotalsResponse total) -> total.professional().name())
                        .thenComparing(total -> total.unit().name()))
                .toList();
    }

    public Map<UUID, CommissionDtos.PayoutResponse> toPayouts(List<CommissionPayout> payouts) {
        Map<UUID, UnitSummary> unitsById = units(payouts, CommissionPayout::getUnitId);
        Map<UUID, String> people = professionals.findNames(ids(payouts, CommissionPayout::getProfessionalId));
        Set<UUID> actors = ids(payouts, CommissionPayout::getCreatedBy);
        actors.addAll(ids(payouts, CommissionPayout::getReversedBy));
        // Aceita null na busca, porque nem todo pagamento foi desfeito.
        Map<UUID, String> userNames = new HashMap<>();
        for (UserSummary user : users.findByIds(actors)) {
            userNames.put(user.id(), user.name());
        }
        return payouts.stream()
                .collect(Collectors.toMap(
                        CommissionPayout::getId,
                        payout -> new CommissionDtos.PayoutResponse(
                                payout.getId(),
                                unitsById.get(payout.getUnitId()),
                                reference(payout.getProfessionalId(), people),
                                payout.getUntil(),
                                payout.getPaidOn(),
                                payout.getAmount(),
                                payout.getItems().size(),
                                payout.getNote(),
                                payout.getCreatedAt(),
                                userNames.get(payout.getCreatedBy()),
                                payout.getReversedAt(),
                                userNames.get(payout.getReversedBy()),
                                payout.getReversalReason())));
    }

    private <T> Map<UUID, UnitSummary> units(Collection<T> records, Function<T, UUID> unitId) {
        return units.findByIds(ids(records, unitId)).stream()
                .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
    }

    private static <T> Set<UUID> ids(Collection<T> records, Function<T, UUID> id) {
        return records.stream().map(id).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    private static CommissionDtos.Reference reference(UUID id, Map<UUID, String> names) {
        return id == null ? null : new CommissionDtos.Reference(id, names.get(id));
    }
}
