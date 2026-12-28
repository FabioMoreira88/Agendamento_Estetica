package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.catalog.ResourceSummary;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.BookableProfessional;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.scheduling.dto.BusyTime;
import com.agendamentoestetica.scheduling.dto.TimeSpan;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class DayAgendaReader {

    /** Usado quando não há agendamento a ignorar. */
    public static final UUID NONE = new UUID(0, 0);

    private final AppointmentRepository appointments;
    private final ProfessionalDirectory professionals;
    private final ServiceCatalog catalog;

    public DayAgendaReader(AppointmentRepository appointments, ProfessionalDirectory professionals, ServiceCatalog catalog) {
        this.appointments = appointments;
        this.professionals = professionals;
        this.catalog = catalog;
    }

    /** @param ignoredId agendamento que está sendo remarcado, cujo horário atual não conta como ocupado */
    public DayAgenda read(UnitSummary unit, LocalDate date, UUID ignoredId) {
        ZoneId zone = ZoneId.of(unit.timeZone());
        Instant from = date.atStartOfDay(zone).toInstant();
        // O intervalo do último atendimento pode passar da meia-noite.
        Instant to = date.plusDays(2).atStartOfDay(zone).toInstant();
        List<BookableProfessional> people = professionals.findBookable(unit.id());
        List<ResourceSummary> resources = catalog.findActiveResources(unit.id());
        return new DayAgenda(
                zone,
                people,
                professionals.findBlocks(unit.id(), from, to),
                resources,
                byOwner(appointments.findBusyProfessionals(
                        people.stream().map(BookableProfessional::id).toList(), from, to, ignoredId)),
                byOwner(appointments.findBusyResources(
                        resources.stream().map(ResourceSummary::id).toList(), from, to, ignoredId)));
    }

    private static Map<UUID, List<TimeSpan>> byOwner(List<BusyTime> busy) {
        return busy.stream()
                .collect(Collectors.groupingBy(
                        BusyTime::ownerId,
                        Collectors.mapping(
                                time -> new TimeSpan(time.startsAt(), time.busyUntil()), Collectors.toList())));
    }
}
