package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.scheduling.dto.AppointmentDtos;
import com.agendamentoestetica.scheduling.dto.Booker;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.scheduling.mapper.AppointmentMapper;
import com.agendamentoestetica.scheduling.repository.AppointmentEventRepository;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import com.agendamentoestetica.scheduling.repository.WaitlistRepository;
import com.agendamentoestetica.scheduling.specification.AppointmentFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private final AppointmentRepository appointments;
    private final AppointmentEventRepository events;
    private final AppointmentAccess access;
    private final AppointmentMapper mapper;
    private final AvailabilityService availability;
    private final AppointmentWriter writer;
    private final WaitlistRepository waitlist;
    private final ClientDirectory clients;
    private final UnitDirectory units;

    public AppointmentService(
            AppointmentRepository appointments,
            AppointmentEventRepository events,
            AppointmentAccess access,
            AppointmentMapper mapper,
            AvailabilityService availability,
            AppointmentWriter writer,
            WaitlistRepository waitlist,
            ClientDirectory clients,
            UnitDirectory units) {
        this.appointments = appointments;
        this.events = events;
        this.access = access;
        this.mapper = mapper;
        this.availability = availability;
        this.writer = writer;
        this.waitlist = waitlist;
        this.clients = clients;
        this.units = units;
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentDtos.Response> list(AppointmentFilter filter, boolean newestFirst, int page, int size) {
        AppointmentAccess.Reach reach = access.reach();
        Sort byStart = Sort.by(newestFirst ? Sort.Direction.DESC : Sort.Direction.ASC, "startsAt", "id");
        Page<Appointment> found = appointments.findAll(
                filter.toSpecification(reach, units.findAll()), PageRequest.of(page, size, byStart));
        Map<UUID, AppointmentDtos.Response> responses = mapper.toResponses(found.getContent());
        return PageResponse.of(found, appointment -> responses.get(appointment.getId()));
    }

    @Transactional(readOnly = true)
    public AppointmentDtos.DetailsResponse get(UUID id) {
        return mapper.toDetails(access.require(id), events.findByAppointmentIdOrderByOccurredAtAscIdAsc(id));
    }

    @Transactional
    public AppointmentDtos.Response create(AppointmentDtos.CreateRequest request) {
        AppointmentAccess.requireManage(request.unitId());
        UnitSummary unit = availability.requireActiveUnit(request.unitId());
        if (clients.findByIds(List.of(request.clientId())).stream().noneMatch(ClientSummary::active)) {
            throw ApiException.invalid("Escolha um cliente ativo.");
        }
        Appointment appointment = writer.book(
                unit,
                request.clientId(),
                request.startsAt(),
                choices(request.items()),
                optional(request.notes()),
                Booker.staff(request.clientId(), request.allowClientOverlap()));
        if (request.waitlistEntryId() != null) {
            waitlist.findById(request.waitlistEntryId())
                    .filter(entry -> entry.getUnitId().equals(unit.id())
                            && entry.getClientId().equals(request.clientId()))
                    .ifPresent(waitlist::delete);
        }
        return mapper.toResponse(appointment);
    }

    @Transactional
    public AppointmentDtos.Response update(UUID id, AppointmentDtos.UpdateRequest request) {
        Appointment appointment = access.require(id);
        AppointmentAccess.requireManage(appointment.getUnitId());
        appointment.requireVersion(request.version());
        if (request.notes() != null) {
            appointment.setNotes(optional(request.notes()));
        }
        if (request.startsAt() != null || request.items() != null) {
            writer.reschedule(
                    appointment,
                    request.startsAt() == null ? localStart(appointment) : request.startsAt(),
                    request.items() == null ? choicesOf(appointment) : choices(request.items()),
                    Booker.staff(appointment.getClientId(), request.allowClientOverlap()));
        }
        appointments.flush();
        return mapper.toResponse(appointment);
    }

    @Transactional
    public AppointmentDtos.Response changeStatus(UUID id, AppointmentDtos.StatusRequest request) {
        Appointment appointment = access.require(id);
        AppointmentStatus next = request.status();
        if (!access.reach().permitted(appointment).contains(next)) {
            throw ApiException.forbidden("Você não tem permissão para esta mudança.");
        }
        appointment.requireVersion(request.version());
        writer.changeStatus(appointment, next, optional(request.reason()), request.cancelledBy());
        return mapper.toResponse(appointment);
    }

    private LocalDateTime localStart(Appointment appointment) {
        UnitSummary unit = units.findByIds(List.of(appointment.getUnitId())).getFirst();
        return LocalDateTime.ofInstant(appointment.getStartsAt(), ZoneId.of(unit.timeZone()));
    }

    private static List<AppointmentDtos.ServiceChoice> choicesOf(Appointment appointment) {
        return appointment.getItems().stream()
                .map(item -> new AppointmentDtos.ServiceChoice(item.getServiceId(), item.getProfessionalId()))
                .toList();
    }

    private static List<AppointmentDtos.ServiceChoice> choices(List<AppointmentDtos.ItemRequest> items) {
        return items.stream()
                .map(item -> new AppointmentDtos.ServiceChoice(item.serviceId(), item.professionalId()))
                .toList();
    }

    private static String optional(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
