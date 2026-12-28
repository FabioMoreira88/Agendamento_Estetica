package com.agendamentoestetica.scheduling.mapper;

import com.agendamentoestetica.catalog.ResourceSummary;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.scheduling.dto.AppointmentDtos;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.entity.AppointmentEvent;
import com.agendamentoestetica.scheduling.entity.AppointmentItem;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.scheduling.service.AppointmentAccess;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class AppointmentMapper {

    private final UnitDirectory units;
    private final ClientDirectory clients;
    private final ServiceCatalog catalog;
    private final ProfessionalDirectory professionals;
    private final UserDirectory users;
    private final AppointmentAccess access;

    public AppointmentMapper(
            UnitDirectory units,
            ClientDirectory clients,
            ServiceCatalog catalog,
            ProfessionalDirectory professionals,
            UserDirectory users,
            AppointmentAccess access) {
        this.units = units;
        this.clients = clients;
        this.catalog = catalog;
        this.professionals = professionals;
        this.users = users;
        this.access = access;
    }

    private record Names(
            Map<UUID, UnitSummary> units,
            Map<UUID, ClientSummary> clients,
            Map<UUID, String> services,
            Map<UUID, String> professionals,
            Map<UUID, String> resources) {}

    public AppointmentDtos.Response toResponse(Appointment appointment) {
        return toResponses(List.of(appointment)).get(appointment.getId());
    }

    /** Busca os nomes de todos de uma vez, para não consultar o banco a cada agendamento. */
    public Map<UUID, AppointmentDtos.Response> toResponses(List<Appointment> appointments) {
        AppointmentAccess.Reach reach = access.reach();
        Names names = findNames(appointments);
        return appointments.stream()
                .collect(Collectors.toMap(
                        Appointment::getId, appointment -> toResponse(appointment, names, reach)));
    }

    public AppointmentDtos.DetailsResponse toDetails(Appointment appointment, List<AppointmentEvent> history) {
        AppointmentDtos.Response response = toResponse(appointment);
        ClientSummary client =
                clients.findByIds(List.of(appointment.getClientId())).getFirst();
        ZoneId zone = ZoneId.of(response.unit().timeZone());
        Map<UUID, String> actors = users
                .findByIds(history.stream()
                        .map(AppointmentEvent::getActorId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(UserSummary::id, UserSummary::name));
        return new AppointmentDtos.DetailsResponse(
                response,
                client.preferences(),
                client.notes(),
                history.stream()
                        .map(event -> new AppointmentDtos.EventResponse(
                                event.getOccurredAt(),
                                actors.get(event.getActorId()),
                                event.getType(),
                                event.getStatus(),
                                local(event.getStartsAt(), zone),
                                event.getReason(),
                                event.getCancelledBy()))
                        .toList());
    }

    public static String local(Instant instant, ZoneId zone) {
        return LocalDateTime.ofInstant(instant, zone).toString();
    }

    private Names findNames(List<Appointment> appointments) {
        return new Names(
                units.findByIds(ids(appointments.stream().map(Appointment::getUnitId))).stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity())),
                clients.findByIds(ids(appointments.stream().map(Appointment::getClientId))).stream()
                        .collect(Collectors.toMap(ClientSummary::id, Function.identity())),
                catalog.findByIds(ids(items(appointments).map(AppointmentItem::getServiceId))).stream()
                        .collect(Collectors.toMap(ServiceSummary::id, ServiceSummary::name)),
                professionals.findNames(ids(items(appointments).map(AppointmentItem::getProfessionalId))),
                catalog
                        .findResourcesByIds(ids(items(appointments).flatMap(item -> item.getResourceIds().stream())))
                        .stream()
                        .collect(Collectors.toMap(ResourceSummary::id, ResourceSummary::name)));
    }

    private static AppointmentDtos.Response toResponse(
            Appointment appointment, Names names, AppointmentAccess.Reach reach) {
        UnitSummary unit = names.units().get(appointment.getUnitId());
        ClientSummary client = names.clients().get(appointment.getClientId());
        ZoneId zone = ZoneId.of(unit.timeZone());
        return new AppointmentDtos.Response(
                appointment.getId(),
                unit,
                new AppointmentDtos.ClientResponse(
                        client.id(),
                        client.name(),
                        reach.read().includes(unit.id()) ? client.phone() : null),
                appointment.getStatus(),
                local(appointment.getStartsAt(), zone),
                local(appointment.getEndsAt(), zone),
                appointment.getItems().stream()
                        .map(item -> new AppointmentDtos.ItemResponse(
                                new AppointmentDtos.Reference(
                                        item.getServiceId(), names.services().get(item.getServiceId())),
                                new AppointmentDtos.Reference(
                                        item.getProfessionalId(),
                                        names.professionals().get(item.getProfessionalId())),
                                item.getResourceIds().stream()
                                        .map(names.resources()::get)
                                        .sorted()
                                        .toList(),
                                item.getPrice(),
                                local(item.getStartsAt(), zone),
                                local(item.getEndsAt(), zone)))
                        .toList(),
                appointment.getTotalPrice(),
                appointment.getNotes(),
                appointment.getRequestedAt(),
                appointment.getStatus().next().stream()
                        .filter(reach.permitted(appointment)::contains)
                        .filter(status -> isTimely(status, appointment, zone))
                        .toList(),
                appointment.getStatus().isOpen() && reach.manage().includes(unit.id()),
                appointment.getVersion());
    }

    /** O check-in vale a partir do dia marcado, e a falta depois do horário. */
    public static boolean isTimely(AppointmentStatus status, Appointment appointment, ZoneId zone) {
        return switch (status) {
            case IN_PROGRESS ->
                !LocalDate.now(zone).isBefore(LocalDate.ofInstant(appointment.getStartsAt(), zone));
            case NO_SHOW -> !Instant.now().isBefore(appointment.getStartsAt());
            default -> true;
        };
    }

    private static Stream<AppointmentItem> items(List<Appointment> appointments) {
        return appointments.stream().map(Appointment::getItems).flatMap(List::stream);
    }

    private static Set<UUID> ids(Stream<UUID> ids) {
        return ids.collect(Collectors.toSet());
    }
}
