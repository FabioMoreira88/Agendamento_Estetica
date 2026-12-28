package com.agendamentoestetica.scheduling.mapper;

import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.scheduling.dto.AppointmentDtos;
import com.agendamentoestetica.scheduling.dto.OnlineBookingDtos;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.entity.AppointmentItem;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** O agendamento como o cliente vê, sem as observações da equipe, as salas nem os dados do cadastro. */
@Component
public class OwnAppointmentMapper {

    private final UnitDirectory units;
    private final ServiceCatalog catalog;
    private final ProfessionalDirectory professionals;

    public OwnAppointmentMapper(UnitDirectory units, ServiceCatalog catalog, ProfessionalDirectory professionals) {
        this.units = units;
        this.catalog = catalog;
        this.professionals = professionals;
    }

    /**
     * @param deadlines até quando cada agendamento pode ser mudado
     * @param openUnits unidades onde o cliente marca sozinho
     */
    public Map<UUID, OnlineBookingDtos.OwnAppointment> toResponses(
            List<Appointment> appointments, Map<UUID, Instant> deadlines, Set<UUID> openUnits) {
        Map<UUID, UnitSummary> unitsById =
                units.findByIds(appointments.stream().map(Appointment::getUnitId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        List<AppointmentItem> items =
                appointments.stream().map(Appointment::getItems).flatMap(List::stream).toList();
        Map<UUID, String> serviceNames = catalog
                .findByIds(items.stream().map(AppointmentItem::getServiceId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ServiceSummary::id, ServiceSummary::name));
        Map<UUID, String> professionalNames = professionals.findNames(
                items.stream().map(AppointmentItem::getProfessionalId).collect(Collectors.toSet()));
        Instant now = Instant.now();
        return appointments.stream()
                .collect(Collectors.toMap(Appointment::getId, appointment -> {
                    UnitSummary unit = unitsById.get(appointment.getUnitId());
                    ZoneId zone = ZoneId.of(unit.timeZone());
                    boolean open = appointment.getStatus().isOpen();
                    Instant until = deadlines.get(appointment.getId());
                    boolean cancellable = open && !now.isAfter(until);
                    return new OnlineBookingDtos.OwnAppointment(
                            appointment.getId(),
                            unit,
                            appointment.getStatus(),
                            appointment.getRequestedAt() != null,
                            AppointmentMapper.local(appointment.getStartsAt(), zone),
                            AppointmentMapper.local(appointment.getEndsAt(), zone),
                            appointment.getItems().stream()
                                    .map(item -> new OnlineBookingDtos.OwnItem(
                                            new AppointmentDtos.Reference(
                                                    item.getServiceId(), serviceNames.get(item.getServiceId())),
                                            new AppointmentDtos.Reference(
                                                    item.getProfessionalId(),
                                                    professionalNames.get(item.getProfessionalId())),
                                            item.getPrice(),
                                            AppointmentMapper.local(item.getStartsAt(), zone),
                                            AppointmentMapper.local(item.getEndsAt(), zone)))
                                    .toList(),
                            appointment.getTotalPrice(),
                            open ? AppointmentMapper.local(until, zone) : null,
                            cancellable,
                            cancellable && openUnits.contains(unit.id()),
                            appointment.getVersion());
                }));
    }
}
