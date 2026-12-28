package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.BlockedTime;
import com.agendamentoestetica.professional.BookableProfessional;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.scheduling.dto.BookedStart;
import com.agendamentoestetica.scheduling.dto.CalendarDtos;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.entity.AppointmentItem;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.scheduling.mapper.AppointmentMapper;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import com.agendamentoestetica.scheduling.specification.AppointmentFilter;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Agenda de uma unidade em blocos de tempo. Quem só vê a própria agenda recebe só a sua coluna. */
@Service
@Transactional(readOnly = true)
public class CalendarService {

    private static final int MAX_DETAILED_DAYS = 7;
    private static final int MAX_SUMMARY_DAYS = 42;

    private final AppointmentRepository appointments;
    private final AppointmentAccess access;
    private final ProfessionalDirectory professionals;
    private final ClientDirectory clients;
    private final ServiceCatalog catalog;
    private final UnitDirectory units;

    public CalendarService(
            AppointmentRepository appointments,
            AppointmentAccess access,
            ProfessionalDirectory professionals,
            ClientDirectory clients,
            ServiceCatalog catalog,
            UnitDirectory units) {
        this.appointments = appointments;
        this.access = access;
        this.professionals = professionals;
        this.clients = clients;
        this.catalog = catalog;
        this.units = units;
    }

    /** @param professionalId nulo para todos da unidade */
    private record View(UnitSummary unit, UUID professionalId, AppointmentAccess.Reach reach) {

        ZoneId zone() {
            return ZoneId.of(unit.timeZone());
        }

        boolean shows(UUID id) {
            return professionalId == null || professionalId.equals(id);
        }

        boolean shows(BlockedTime block) {
            return block.professionalId() == null || shows(block.professionalId());
        }
    }

    public CalendarDtos.Response get(UUID unitId, UUID professionalId, LocalDate from, LocalDate to) {
        requireRange(from, to, MAX_DETAILED_DAYS);
        View view = requireView(unitId, professionalId);
        ZoneId zone = view.zone();
        AppointmentFilter filter = new AppointmentFilter(unitId, view.professionalId(), null, null, false, from, to);
        List<Appointment> found =
                appointments.findAll(filter.toSpecification(view.reach(), List.of(view.unit()))).stream()
                        .filter(appointment -> appointment.getStatus().occupiesTime())
                        .toList();
        List<CalendarDtos.Event> events = toEvents(found, view);
        List<CalendarDtos.Block> blocks = professionals
                .findBlocks(unitId, start(from, zone), start(to.plusDays(1), zone))
                .stream()
                .filter(view::shows)
                .map(block -> new CalendarDtos.Block(
                        block.professionalId(),
                        AppointmentMapper.local(block.startsAt(), zone),
                        AppointmentMapper.local(block.endsAt(), zone)))
                .toList();
        return new CalendarDtos.Response(view.unit(), toColumns(view, events), events, blocks);
    }

    public List<CalendarDtos.Day> summarize(UUID unitId, UUID professionalId, LocalDate from, LocalDate to) {
        requireRange(from, to, MAX_SUMMARY_DAYS);
        View view = requireView(unitId, professionalId);
        ZoneId zone = view.zone();
        Instant start = start(from, zone);
        Instant end = start(to.plusDays(1), zone);
        boolean everyone = view.professionalId() == null;
        Map<LocalDate, List<BookedStart>> byDay = appointments
                .findStarts(unitId, everyone, everyone ? DayAgendaReader.NONE : view.professionalId(), start, end)
                .stream()
                .collect(Collectors.groupingBy(booked -> LocalDate.ofInstant(booked.startsAt(), zone)));
        // Sem profissional escolhido, a folga de uma pessoa não fecha o dia.
        List<BlockedTime> blocks = professionals.findBlocks(unitId, start, end).stream()
                .filter(block -> block.professionalId() == null
                        || block.professionalId().equals(view.professionalId()))
                .toList();
        return from.datesUntil(to.plusDays(1))
                .map(date -> {
                    List<BookedStart> booked = byDay.getOrDefault(date, List.of());
                    return new CalendarDtos.Day(
                            date,
                            booked.size(),
                            booked.stream()
                                    .filter(appointment -> appointment.status() == AppointmentStatus.PENDING)
                                    .count(),
                            blocks.stream().anyMatch(block -> !block.startsAt().isAfter(start(date, zone))
                                    && !block.endsAt().isBefore(start(date.plusDays(1), zone))));
                })
                .toList();
    }

    private View requireView(UUID unitId, UUID professionalId) {
        AppointmentAccess.Reach reach = access.reach();
        UnitSummary unit = units.findByIds(Set.of(unitId)).stream()
                .filter(found -> reach.read().includes(unitId) || reach.own().includes(unitId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Unidade não encontrada."));
        if (reach.read().includes(unitId)) {
            return new View(unit, professionalId, reach);
        }
        if (reach.professionalId() == null) {
            throw ApiException.forbidden("Seu usuário não está ligado a um profissional. Fale com um administrador.");
        }
        return new View(unit, reach.professionalId(), reach);
    }

    private List<CalendarDtos.Event> toEvents(List<Appointment> found, View view) {
        ZoneId zone = view.zone();
        Map<UUID, String> clientNames = clients
                .findByIds(found.stream().map(Appointment::getClientId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ClientSummary::id, ClientSummary::name));
        Map<UUID, String> serviceNames = catalog
                .findByIds(found.stream()
                        .flatMap(appointment -> appointment.getItems().stream())
                        .map(AppointmentItem::getServiceId)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ServiceSummary::id, ServiceSummary::name));
        return found.stream()
                .flatMap(appointment -> appointment.getItems().stream()
                        .filter(item -> view.shows(item.getProfessionalId()))
                        .map(item -> new CalendarDtos.Event(
                                appointment.getId(),
                                item.getProfessionalId(),
                                appointment.getStatus(),
                                clientNames.get(appointment.getClientId()),
                                serviceNames.get(item.getServiceId()),
                                AppointmentMapper.local(item.getStartsAt(), zone),
                                AppointmentMapper.local(item.getEndsAt(), zone))))
                .sorted(Comparator.comparing(CalendarDtos.Event::startsAt))
                .toList();
    }

    /** Quem saiu da unidade continua aparecendo nos dias em que atendeu. */
    private List<CalendarDtos.ProfessionalColumn> toColumns(View view, List<CalendarDtos.Event> events) {
        List<CalendarDtos.ProfessionalColumn> columns = new ArrayList<>();
        for (BookableProfessional professional : professionals.findBookable(view.unit().id())) {
            if (view.shows(professional.id())) {
                columns.add(new CalendarDtos.ProfessionalColumn(
                        professional.id(),
                        professional.name(),
                        professional.workWeek().periods().stream()
                                .map(period -> new CalendarDtos.Period(
                                        period.day(),
                                        period.startsAt().toString(),
                                        period.endsAt().toString()))
                                .toList()));
            }
        }
        Set<UUID> missing = Stream.concat(
                        events.stream().map(CalendarDtos.Event::professionalId),
                        Stream.ofNullable(view.professionalId()))
                .filter(id -> columns.stream().noneMatch(column -> column.id().equals(id)))
                .collect(Collectors.toSet());
        professionals
                .findNames(missing)
                .forEach((id, name) -> columns.add(new CalendarDtos.ProfessionalColumn(id, name, List.of())));
        return columns;
    }

    private static Instant start(LocalDate date, ZoneId zone) {
        return date.atStartOfDay(zone).toInstant();
    }

    private static void requireRange(LocalDate from, LocalDate to, int maxDays) {
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days < 1 || days > maxDays) {
            throw ApiException.invalid("Escolha um período de 1 a %d dias.".formatted(maxDays));
        }
    }
}
