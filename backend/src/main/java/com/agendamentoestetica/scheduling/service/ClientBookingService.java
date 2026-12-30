package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.catalog.OnlineService;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientDirectory.AccountClients;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.organization.UnitContact;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.BookableProfessional;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.scheduling.ChangeDeadlines;
import com.agendamentoestetica.scheduling.dto.AppointmentDtos;
import com.agendamentoestetica.scheduling.dto.Booker;
import com.agendamentoestetica.scheduling.dto.OnlineBookingDtos;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.entity.AppointmentItem;
import com.agendamentoestetica.scheduling.entity.OnlineBookingSetting;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.scheduling.enums.CancelledBy;
import com.agendamentoestetica.scheduling.mapper.OwnAppointmentMapper;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Agenda do próprio cliente. Ele alcança só os seus cadastros. O que ele marca ou remarca guarda o horário na agenda,
 * mas espera a confirmação da recepção.
 */
@Service
public class ClientBookingService {

    /** Impede que uma pessoa sozinha ocupe a agenda com pedidos. */
    private static final int MAX_REQUESTS = 3;

    private static final String DEFAULT_REASON = "Cancelado pelo cliente no aplicativo";

    private final AppointmentRepository appointments;
    private final AppointmentWriter writer;
    private final AvailabilityService availability;
    private final OnlineBookingSettingService settings;
    private final OwnAppointmentMapper mapper;
    private final ChangeDeadlines deadlines;
    private final ClientDirectory clients;
    private final ServiceCatalog catalog;
    private final ProfessionalDirectory professionals;
    private final UnitDirectory units;
    private final JdbcClient jdbc;

    public ClientBookingService(
            AppointmentRepository appointments,
            AppointmentWriter writer,
            AvailabilityService availability,
            OnlineBookingSettingService settings,
            OwnAppointmentMapper mapper,
            ChangeDeadlines deadlines,
            ClientDirectory clients,
            ServiceCatalog catalog,
            ProfessionalDirectory professionals,
            UnitDirectory units,
            JdbcClient jdbc) {
        this.appointments = appointments;
        this.writer = writer;
        this.availability = availability;
        this.settings = settings;
        this.mapper = mapper;
        this.deadlines = deadlines;
        this.clients = clients;
        this.catalog = catalog;
        this.professionals = professionals;
        this.units = units;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<OnlineBookingDtos.UnitResponse> listUnits() {
        clients.requireOwn();
        List<UnitSummary> active = units.findActive();
        List<UUID> ids = active.stream().map(UnitSummary::id).toList();
        Map<UUID, UnitContact> contacts =
                units.findContacts(ids).stream().collect(Collectors.toMap(UnitContact::unitId, Function.identity()));
        Map<UUID, OnlineBookingSetting> settingsByUnit = settings.find(ids);
        Map<UUID, Integer> noticeHours = deadlines.findNoticeHours(ids);
        List<OnlineService> online = catalog.findOnline();
        return active.stream()
                .map(unit -> new OnlineBookingDtos.UnitResponse(
                        unit,
                        contacts.get(unit.id()).phone(),
                        contacts.get(unit.id()).address(),
                        settingsByUnit.get(unit.id()).isEnabled(),
                        !servicesIn(unit.id(), online).isEmpty(),
                        settingsByUnit.get(unit.id()).getDaysAhead(),
                        noticeHours.get(unit.id())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OnlineBookingDtos.ServiceResponse> listServices(UUID unitId) {
        clients.requireOwn();
        return servicesIn(availability.requireActiveUnit(unitId).id(), catalog.findOnline());
    }

    /** Só os serviços que alguém faz na unidade. Quem não tem horário de trabalho nela nunca teria uma vaga. */
    private List<OnlineBookingDtos.ServiceResponse> servicesIn(UUID unitId, List<OnlineService> online) {
        List<BookableProfessional> people = professionals.findBookable(unitId).stream()
                .filter(person -> !person.workWeek().periods().isEmpty())
                .toList();
        return online.stream()
                .map(service -> new OnlineBookingDtos.ServiceResponse(
                        service.id(),
                        service.name(),
                        service.description(),
                        service.category(),
                        service.durationMinutes(),
                        service.price(),
                        people.stream()
                                .filter(person -> person.serviceIds().contains(service.id()))
                                .map(person -> new AppointmentDtos.Reference(person.id(), person.name()))
                                .toList()))
                .filter(service -> !service.professionals().isEmpty())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentDtos.Slot> searchAvailability(AppointmentDtos.AvailabilityRequest request) {
        AccountClients own = clients.requireOwn();
        Period period = requireOpenPeriod(request.unitId());
        Appointment rescheduled = request.appointmentId() == null ? null : require(own, request.appointmentId());
        List<UUID> serviceIds = request.items().stream()
                .map(AppointmentDtos.ServiceChoice::serviceId)
                .toList();
        if (rescheduled == null) {
            requireOnline(serviceIds);
        } else {
            requireSame(rescheduled, period.unit().id(), serviceIds);
        }
        if (request.date().isAfter(period.lastDay())) {
            return List.of();
        }
        return availability.find(
                period.unit(), request.date(), request.items(), rescheduled, period.earliest());
    }

    @Transactional(readOnly = true)
    public PageResponse<OnlineBookingDtos.OwnAppointment> list(boolean upcoming, int page, int size) {
        Set<UUID> own = clients.requireOwn().ids();
        Instant now = Instant.now();
        Page<Appointment> found = upcoming
                ? appointments.findUpcoming(own, now, PageRequest.of(page, size, Sort.by("startsAt", "id")))
                : appointments.findPast(
                        own, now, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "startsAt", "id")));
        Map<UUID, OnlineBookingDtos.OwnAppointment> responses = toResponses(found.getContent());
        return PageResponse.of(found, appointment -> responses.get(appointment.getId()));
    }

    @Transactional(readOnly = true)
    public OnlineBookingDtos.OwnAppointment get(UUID id) {
        return toResponse(require(clients.requireOwn(), id));
    }

    @Transactional
    public OnlineBookingDtos.OwnAppointment book(OnlineBookingDtos.BookRequest request) {
        AccountClients own = clients.requireOwn();
        if (clients.findByIds(List.of(own.mainId())).stream().noneMatch(ClientSummary::active)) {
            throw ApiException.conflict("Seu cadastro está desativado. Fale com a unidade.");
        }
        Period period = requireOpenPeriod(request.unitId());
        requireOnline(request.items().stream()
                .map(AppointmentDtos.ItemRequest::serviceId)
                .toList());
        period.require(request.startsAt());
        lockClient(own);
        if (appointments.countRequested(own.ids(), Instant.now()) >= MAX_REQUESTS) {
            throw ApiException.conflict("Você já tem " + MAX_REQUESTS
                    + " pedidos esperando a recepção. Espere uma resposta para pedir outro horário.");
        }
        return toResponse(writer.book(
                period.unit(),
                own.mainId(),
                request.startsAt(),
                choices(request.items()),
                null,
                Booker.client(own.ids())));
    }

    @Transactional
    public OnlineBookingDtos.OwnAppointment reschedule(UUID id, OnlineBookingDtos.RescheduleRequest request) {
        AccountClients own = clients.requireOwn();
        Appointment appointment = require(own, id);
        appointment.requireVersion(request.version());
        requireInTime(appointment);
        Period period = requireOpenPeriod(appointment.getUnitId());
        requireSame(
                appointment,
                period.unit().id(),
                request.items().stream()
                        .map(AppointmentDtos.ItemRequest::serviceId)
                        .toList());
        period.require(request.startsAt());
        lockClient(own);
        writer.reschedule(appointment, request.startsAt(), choices(request.items()), Booker.client(own.ids()));
        return toResponse(appointment);
    }

    @Transactional
    public OnlineBookingDtos.OwnAppointment cancel(UUID id, OnlineBookingDtos.CancelRequest request) {
        Appointment appointment = require(clients.requireOwn(), id);
        appointment.requireVersion(request.version());
        requireInTime(appointment);
        String reason = request.reason() == null || request.reason().isBlank()
                ? DEFAULT_REASON
                : request.reason().strip();
        writer.changeStatus(appointment, AppointmentStatus.CANCELLED, reason, CancelledBy.CLIENT);
        return toResponse(appointment);
    }

    /** O agendamento de outra pessoa responde "não encontrado", para não confirmar que ele existe. */
    private Appointment require(AccountClients own, UUID id) {
        return appointments
                .findById(id)
                .filter(appointment -> own.ids().contains(appointment.getClientId()))
                .orElseThrow(() -> ApiException.notFound("Agendamento não encontrado."));
    }

    private void requireInTime(Appointment appointment) {
        if (!appointment.getStatus().isOpen()) {
            throw ApiException.conflict("Este horário não pode mais ser mudado.");
        }
        if (Instant.now().isAfter(deadlinesOf(List.of(appointment)).get(appointment.getId()))) {
            throw ApiException.conflict("O prazo para mudar pelo aplicativo já passou. Fale com a unidade.");
        }
    }

    private void requireOnline(Collection<UUID> serviceIds) {
        Set<UUID> online = catalog.findOnline().stream().map(OnlineService::id).collect(Collectors.toSet());
        if (!online.containsAll(serviceIds)) {
            throw ApiException.invalid("Um dos serviços só pode ser marcado pela recepção.");
        }
    }

    private static void requireSame(Appointment appointment, UUID unitId, List<UUID> serviceIds) {
        List<UUID> booked = appointment.getItems().stream()
                .map(AppointmentItem::getServiceId)
                .toList();
        if (!appointment.getUnitId().equals(unitId) || !booked.equals(serviceIds)) {
            throw ApiException.invalid("Para trocar a unidade ou os serviços, cancele e peça outro horário.");
        }
    }

    /** Dois pedidos ao mesmo tempo não passam do limite, nem quando são em unidades diferentes. */
    private void lockClient(AccountClients own) {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))")
                .param("key", "client-booking:" + own.mainId())
                .query(row -> {});
    }

    private Period requireOpenPeriod(UUID unitId) {
        UnitSummary unit = availability.requireActiveUnit(unitId);
        OnlineBookingSetting setting = settings.find(List.of(unit.id())).get(unit.id());
        if (!setting.isEnabled()) {
            throw ApiException.conflict("Nesta unidade, os horários são marcados só pela recepção.");
        }
        ZoneId zone = ZoneId.of(unit.timeZone());
        return new Period(
                unit,
                zone,
                Instant.now().plus(Duration.ofHours(setting.getLeadHours())),
                LocalDate.now(zone).plusDays(setting.getDaysAhead()));
    }

    /** Quando o cliente pode marcar sozinho em uma unidade. */
    private record Period(UnitSummary unit, ZoneId zone, Instant earliest, LocalDate lastDay) {

        void require(LocalDateTime startsAt) {
            boolean offered = startsAt.getMinute() % AvailabilityService.SLOT_MINUTES == 0
                    && startsAt.getSecond() == 0
                    && startsAt.getNano() == 0
                    && !startsAt.atZone(zone).toInstant().isBefore(earliest)
                    && !startsAt.toLocalDate().isAfter(lastDay);
            if (!offered) {
                throw ApiException.invalid("Escolha um dos horários oferecidos.");
            }
        }
    }

    private Map<UUID, Instant> deadlinesOf(List<Appointment> found) {
        return deadlines.find(
                found.stream().map(BookedAppointmentsService::toBooked).toList());
    }

    private OnlineBookingDtos.OwnAppointment toResponse(Appointment appointment) {
        return toResponses(List.of(appointment)).get(appointment.getId());
    }

    private Map<UUID, OnlineBookingDtos.OwnAppointment> toResponses(List<Appointment> found) {
        Set<UUID> openUnits =
                settings.find(found.stream().map(Appointment::getUnitId).collect(Collectors.toSet())).values().stream()
                        .filter(OnlineBookingSetting::isEnabled)
                        .map(OnlineBookingSetting::getUnitId)
                        .collect(Collectors.toSet());
        return mapper.toResponses(found, deadlinesOf(found), openUnits);
    }

    private static List<AppointmentDtos.ServiceChoice> choices(List<AppointmentDtos.ItemRequest> items) {
        return items.stream()
                .map(item -> new AppointmentDtos.ServiceChoice(item.serviceId(), item.professionalId()))
                .toList();
    }
}
