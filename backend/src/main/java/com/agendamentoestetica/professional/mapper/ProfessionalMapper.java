package com.agendamentoestetica.professional.mapper;

import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.dto.ProfessionalDetails;
import com.agendamentoestetica.professional.dto.ProfessionalDtos;
import com.agendamentoestetica.professional.entity.Professional;
import com.agendamentoestetica.professional.entity.WorkPeriod;
import com.agendamentoestetica.professional.service.ProfessionalAccess;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ProfessionalMapper {

    private final UnitDirectory units;
    private final ServiceCatalog services;
    private final UserDirectory users;
    private final ProfessionalAccess access;

    public ProfessionalMapper(UnitDirectory units, ServiceCatalog services, UserDirectory users, ProfessionalAccess access) {
        this.units = units;
        this.services = services;
        this.users = users;
        this.access = access;
    }

    public ProfessionalDtos.Response toResponse(Professional professional) {
        return toResponses(List.of(professional)).get(professional.getId());
    }

    /** Busca os nomes de todos de uma vez, para não consultar o banco a cada profissional. */
    public Map<UUID, ProfessionalDtos.Response> toResponses(List<Professional> professionals) {
        List<ProfessionalDetails> details =
                professionals.stream().map(Professional::getDetails).toList();
        List<UnitSummary> unitsFound = units.findByIds(idsOf(details, ProfessionalDetails::unitIds));
        List<ServiceSummary> servicesFound = services.findByIds(idsOf(details, ProfessionalDetails::serviceIds));
        Map<UUID, UserSummary> usersById = users
                .findByIds(details.stream()
                        .map(ProfessionalDetails::userId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(UserSummary::id, Function.identity()));
        return professionals.stream()
                .collect(Collectors.toMap(
                        Professional::getId,
                        professional -> toResponse(professional, unitsFound, servicesFound, usersById)));
    }

    private ProfessionalDtos.Response toResponse(
            Professional professional,
            List<UnitSummary> units,
            List<ServiceSummary> services,
            Map<UUID, UserSummary> usersById) {
        ProfessionalDetails details = professional.getDetails();
        boolean contact = access.canSeeContact(details.unitIds());
        return new ProfessionalDtos.Response(
                professional.getId(),
                details.name(),
                contact ? details.phone() : null,
                contact ? details.email() : null,
                details.specialties(),
                contact && details.userId() != null ? usersById.get(details.userId()) : null,
                contact ? details.bond() : null,
                units.stream()
                        .filter(unit -> details.unitIds().contains(unit.id()))
                        .toList(),
                services.stream()
                        .filter(service -> details.serviceIds().contains(service.id()))
                        .toList(),
                professional.getSchedule().stream()
                        .map(period -> new ProfessionalDtos.PeriodResponse(
                                period.unitId(),
                                period.day(),
                                period.startsAt().toString(),
                                period.endsAt().toString()))
                        .toList(),
                professional.isActive(),
                access.canEdit(details.unitIds()),
                professional.getVersion(),
                null);
    }

    /** Dados da pessoa, dos quais a auditoria guarda só os nomes dos campos. */
    public static Map<String, Object> personalState(Professional professional) {
        ProfessionalDetails details = professional.getDetails();
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", details.name());
        state.put("phone", details.phone());
        state.put("email", details.email());
        state.put("specialties", details.specialties());
        state.put("account", details.userId());
        return state;
    }

    public Map<String, Object> workState(Professional professional) {
        ProfessionalDetails details = professional.getDetails();
        Map<String, Object> state = new LinkedHashMap<>();
        state.put(
                "units",
                units.findByIds(details.unitIds()).stream()
                        .map(UnitSummary::name)
                        .toList());
        state.put(
                "services",
                services.findByIds(details.serviceIds()).stream()
                        .map(ServiceSummary::name)
                        .toList());
        state.put("schedule", scheduleState(professional.getSchedule()));
        state.put("bond", details.bond());
        state.put("active", professional.isActive());
        return state;
    }

    public static List<String> scheduleState(Collection<WorkPeriod> schedule) {
        return schedule.stream()
                .map(period -> period.day() + " " + period.startsAt() + "-" + period.endsAt())
                .toList();
    }

    private static Set<UUID> idsOf(
            List<ProfessionalDetails> details, Function<ProfessionalDetails, Set<UUID>> field) {
        return details.stream().map(field).flatMap(Set::stream).collect(Collectors.toSet());
    }
}
