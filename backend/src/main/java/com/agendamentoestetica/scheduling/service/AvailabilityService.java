package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.catalog.BookableService;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.scheduling.dto.AppointmentDtos;
import com.agendamentoestetica.scheduling.dto.Plan;
import com.agendamentoestetica.scheduling.dto.PlannedItem;
import com.agendamentoestetica.scheduling.dto.RequestedService;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.entity.AppointmentItem;
import com.agendamentoestetica.scheduling.mapper.AppointmentMapper;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvailabilityService {

    static final int SLOT_MINUTES = 15;
    private static final int SLOTS_IN_A_DAY = 24 * 60 / SLOT_MINUTES;

    private final AppointmentRepository appointments;
    private final DayAgendaReader agendas;
    private final ServiceCatalog catalog;
    private final UnitDirectory units;

    public AvailabilityService(
            AppointmentRepository appointments, DayAgendaReader agendas, ServiceCatalog catalog, UnitDirectory units) {
        this.appointments = appointments;
        this.agendas = agendas;
        this.catalog = catalog;
        this.units = units;
    }

    @Transactional(readOnly = true)
    public List<AppointmentDtos.Slot> search(AppointmentDtos.AvailabilityRequest request) {
        AppointmentAccess.requireManage(request.unitId());
        UnitSummary unit = requireActiveUnit(request.unitId());
        Appointment rescheduled = request.appointmentId() == null
                ? null
                : appointments
                        .findById(request.appointmentId())
                        .filter(appointment -> appointment.getUnitId().equals(unit.id()))
                        .orElseThrow(() -> ApiException.notFound("Agendamento não encontrado."));
        return find(unit, request.date(), request.items(), rescheduled, Instant.now());
    }

    /**
     * Não confere permissões.
     *
     * @param rescheduled agendamento que está sendo remarcado, ou nulo
     * @param earliest o primeiro instante que pode ser oferecido
     */
    @Transactional(readOnly = true)
    public List<AppointmentDtos.Slot> find(
            UnitSummary unit,
            LocalDate date,
            List<AppointmentDtos.ServiceChoice> choices,
            Appointment rescheduled,
            Instant earliest) {
        List<RequestedService> services =
                toRequested(choices, rescheduled == null ? List.of() : rescheduled.getItems());
        DayAgenda agenda =
                agendas.read(unit, date, rescheduled == null ? DayAgendaReader.NONE : rescheduled.getId());
        Map<UUID, String> names = agenda.professionals().stream()
                .collect(Collectors.toMap(professional -> professional.id(), professional -> professional.name()));
        ZoneId zone = agenda.zone();
        return starts(date, zone)
                .filter(start -> !start.isBefore(earliest))
                .map(start -> agenda.plan(start, services))
                .filter(Plan::fits)
                .map(plan -> new AppointmentDtos.Slot(
                        AppointmentMapper.local(plan.startsAt(), zone),
                        AppointmentMapper.local(plan.endsAt(), zone),
                        plan.items().stream()
                                .map(PlannedItem::professionalId)
                                .map(id -> new AppointmentDtos.Reference(id, names.get(id)))
                                .toList()))
                .toList();
    }

    /** Horários que a tela oferece em um dia, a partir de agora. */
    public static Stream<Instant> starts(LocalDate date, ZoneId zone) {
        Instant now = Instant.now();
        return IntStream.range(0, SLOTS_IN_A_DAY)
                .mapToObj(slot -> date.atTime(LocalTime.MIDNIGHT.plusMinutes((long) slot * SLOT_MINUTES))
                        .atZone(zone)
                        .toInstant())
                .distinct()
                .filter(start -> !start.isBefore(now));
    }

    public UnitSummary requireActiveUnit(UUID unitId) {
        return units.findByIds(List.of(unitId)).stream()
                .filter(UnitSummary::active)
                .findFirst()
                .orElseThrow(() -> ApiException.invalid("Escolha uma unidade ativa."));
    }

    /** Serviços novos precisam estar ativos. Os que já estavam no agendamento mantêm o preço e a duração. */
    public List<RequestedService> toRequested(
            List<AppointmentDtos.ServiceChoice> choices, List<AppointmentItem> booked) {
        Map<UUID, BookableService> services = catalog
                .findBookable(choices.stream()
                        .map(AppointmentDtos.ServiceChoice::serviceId)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(BookableService::id, Function.identity()));
        Map<UUID, AppointmentItem> bookedByService = booked.stream()
                .collect(Collectors.toMap(AppointmentItem::getServiceId, Function.identity(), (first, other) -> first));
        return choices.stream()
                .map(choice -> {
                    BookableService service = services.get(choice.serviceId());
                    AppointmentItem before = bookedByService.get(choice.serviceId());
                    if (service == null || (before == null && !service.active())) {
                        throw ApiException.invalid("Escolha serviços ativos.");
                    }
                    return before == null
                            ? RequestedService.of(service, choice.professionalId())
                            : RequestedService.of(service, choice.professionalId(), before);
                })
                .toList();
    }
}
