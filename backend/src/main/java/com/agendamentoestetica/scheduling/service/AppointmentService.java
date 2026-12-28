package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.scheduling.AppointmentCompleted;
import com.agendamentoestetica.scheduling.AppointmentReleased;
import com.agendamentoestetica.scheduling.AppointmentScheduled;
import com.agendamentoestetica.scheduling.ClientArrived;
import com.agendamentoestetica.scheduling.dto.AppointmentDtos;
import com.agendamentoestetica.scheduling.dto.Plan;
import com.agendamentoestetica.scheduling.dto.RequestedService;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.entity.AppointmentEvent;
import com.agendamentoestetica.scheduling.entity.AppointmentItem;
import com.agendamentoestetica.scheduling.enums.AppointmentEventType;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.scheduling.enums.CancelledBy;
import com.agendamentoestetica.scheduling.mapper.AppointmentMapper;
import com.agendamentoestetica.scheduling.repository.AppointmentEventRepository;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import com.agendamentoestetica.scheduling.repository.WaitlistRepository;
import com.agendamentoestetica.scheduling.specification.AppointmentFilter;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.enums.ErrorCode;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private static final String ENTITY_TYPE = "appointment";

    private final AppointmentRepository appointments;
    private final AppointmentEventRepository events;
    private final AppointmentAccess access;
    private final AppointmentMapper mapper;
    private final AvailabilityService availability;
    private final DayAgendaReader agendas;
    private final WaitlistRepository waitlist;
    private final ClientDirectory clients;
    private final ServiceCatalog catalog;
    private final UnitDirectory units;
    private final AuditTrail audit;
    private final JdbcClient jdbc;
    private final ApplicationEventPublisher publisher;

    public AppointmentService(
            AppointmentRepository appointments,
            AppointmentEventRepository events,
            AppointmentAccess access,
            AppointmentMapper mapper,
            AvailabilityService availability,
            DayAgendaReader agendas,
            WaitlistRepository waitlist,
            ClientDirectory clients,
            ServiceCatalog catalog,
            UnitDirectory units,
            AuditTrail audit,
            JdbcClient jdbc,
            ApplicationEventPublisher publisher) {
        this.appointments = appointments;
        this.events = events;
        this.access = access;
        this.mapper = mapper;
        this.availability = availability;
        this.agendas = agendas;
        this.waitlist = waitlist;
        this.clients = clients;
        this.catalog = catalog;
        this.units = units;
        this.audit = audit;
        this.jdbc = jdbc;
        this.publisher = publisher;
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
        lockAgenda(unit.id());
        Plan plan = requirePlan(
                unit, request.startsAt(), availability.toRequested(choices(request.items()), List.of()), null);
        requireFreeClient(request.clientId(), plan, null, request.allowClientOverlap());

        Appointment appointment = save(new Appointment(unit.id(), request.clientId(), plan, optional(request.notes())));
        if (request.waitlistEntryId() != null) {
            waitlist.findById(request.waitlistEntryId())
                    .filter(entry -> entry.getUnitId().equals(unit.id())
                            && entry.getClientId().equals(request.clientId()))
                    .ifPresent(waitlist::delete);
        }
        events.save(event(appointment, AppointmentEventType.CREATED));
        record("appointment.created", appointment, AuditChanges.created(state(appointment, unit)));
        publishScheduled(appointment, AppointmentScheduled.Change.BOOKED);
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
            reschedule(appointment, request);
        }
        appointments.flush();
        return mapper.toResponse(appointment);
    }

    private void reschedule(Appointment appointment, AppointmentDtos.UpdateRequest request) {
        if (!appointment.getStatus().isOpen()) {
            throw ApiException.conflict("Só é possível remarcar antes do check-in.");
        }
        UnitSummary unit = availability.requireActiveUnit(appointment.getUnitId());
        List<AppointmentItem> booked = appointment.getItems();
        List<AppointmentDtos.ServiceChoice> choices = request.items() == null
                ? booked.stream()
                        .map(item -> new AppointmentDtos.ServiceChoice(item.getServiceId(), item.getProfessionalId()))
                        .toList()
                : choices(request.items());
        LocalDateTime startsAt = request.startsAt() == null
                ? LocalDateTime.ofInstant(appointment.getStartsAt(), ZoneId.of(unit.timeZone()))
                : request.startsAt();
        lockAgenda(unit.id());
        Plan plan = requirePlan(unit, startsAt, availability.toRequested(choices, booked), appointment.getId());
        requireFreeClient(appointment.getClientId(), plan, appointment.getId(), request.allowClientOverlap());

        Map<String, Object> before = state(appointment, unit);
        Instant startBefore = appointment.getStartsAt();
        List<UUID> professionalsBefore = professionalsOf(appointment);
        appointment.clearItems();
        appointments.flush();
        appointment.setPlan(plan);
        save(appointment);
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(appointment, unit));
        if (!professionalsBefore.equals(professionalsOf(appointment))) {
            changes.put("professionals", new AuditEntry.Change(null, null));
        }
        if (!changes.isEmpty()) {
            events.save(event(appointment, AppointmentEventType.RESCHEDULED));
            record("appointment.rescheduled", appointment, changes);
        }
        if (!appointment.getStartsAt().equals(startBefore)) {
            publishScheduled(appointment, AppointmentScheduled.Change.RESCHEDULED);
        }
    }

    @Transactional
    public AppointmentDtos.Response changeStatus(UUID id, AppointmentDtos.StatusRequest request) {
        Appointment appointment = access.require(id);
        AppointmentStatus next = request.status();
        if (!access.reach().permitted(appointment).contains(next)) {
            throw ApiException.forbidden("Você não tem permissão para esta mudança.");
        }
        appointment.requireVersion(request.version());
        AppointmentStatus before = appointment.getStatus();
        if (!before.next().contains(next)) {
            throw ApiException.conflict("A situação atual do agendamento não permite esta mudança.");
        }
        ZoneId zone = ZoneId.of(
                units.findByIds(List.of(appointment.getUnitId())).getFirst().timeZone());
        if (!AppointmentMapper.isTimely(next, appointment, zone)) {
            throw ApiException.conflict(
                    next == AppointmentStatus.NO_SHOW
                            ? "A falta só pode ser registrada depois do horário marcado."
                            : "O check-in só pode ser feito a partir do dia marcado.");
        }
        String reason = optional(request.reason());
        CancelledBy cancelledBy = next == AppointmentStatus.CANCELLED ? request.cancelledBy() : null;
        if (next == AppointmentStatus.CANCELLED && (reason == null || cancelledBy == null)) {
            throw ApiException.invalid("Informe quem cancelou e o motivo.");
        }
        appointment.changeStatus(next);
        appointments.flush();
        events.save(new AppointmentEvent(
                appointment,
                CurrentUser.id().orElse(null),
                AppointmentEventType.STATUS_CHANGED,
                reason,
                cancelledBy));
        record(
                "appointment.status_changed",
                appointment,
                Map.of("appointmentStatus", new AuditEntry.Change(before, next)));
        publishOutcome(appointment, cancelledBy);
        return mapper.toResponse(appointment);
    }

    /** Avisa os outros módulos quando o atendimento é confirmado, começa, termina ou não vai mais acontecer. */
    private void publishOutcome(Appointment appointment, CancelledBy cancelledBy) {
        switch (appointment.getStatus()) {
            case CONFIRMED -> publishScheduled(appointment, AppointmentScheduled.Change.CONFIRMED);
            case IN_PROGRESS ->
                publisher.publishEvent(new ClientArrived(
                        appointment.getId(),
                        appointment.getUnitId(),
                        appointment.getClientId(),
                        appointment.getStartsAt(),
                        appointment.getItems().stream()
                                .map(item -> new ClientArrived.AttendedService(
                                        item.getServiceId(), item.getProfessionalId(), item.getPrice()))
                                .toList()));
            case COMPLETED ->
                publisher.publishEvent(new AppointmentCompleted(
                        appointment.getId(), appointment.getUnitId(), appointment.getStartsAt()));
            case CANCELLED ->
                publishReleased(
                        appointment,
                        cancelledBy == CancelledBy.CLIENT
                                ? AppointmentReleased.Cause.CLIENT_CANCELLED
                                : AppointmentReleased.Cause.ESTABLISHMENT_CANCELLED);
            case NO_SHOW -> publishReleased(appointment, AppointmentReleased.Cause.NO_SHOW);
            default -> {}
        }
    }

    private void publishReleased(Appointment appointment, AppointmentReleased.Cause cause) {
        publisher.publishEvent(new AppointmentReleased(
                appointment.getId(),
                appointment.getUnitId(),
                appointment.getClientId(),
                appointment.getStartsAt(),
                cause));
    }

    private void publishScheduled(Appointment appointment, AppointmentScheduled.Change change) {
        publisher.publishEvent(new AppointmentScheduled(
                appointment.getId(),
                appointment.getUnitId(),
                appointment.getClientId(),
                appointment.getStartsAt(),
                appointment.getVersion(),
                change));
    }

    /**
     * Marca um atendimento de cada vez por unidade. Assim, duas recepcionistas nunca escolhem a mesma sala quando há
     * outra livre. As restrições do banco continuam valendo como última garantia, inclusive entre unidades.
     */
    private void lockAgenda(UUID unitId) {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))")
                .param("key", "agenda:" + unitId)
                .query(row -> {});
    }

    private Plan requirePlan(
            UnitSummary unit, LocalDateTime localStart, List<RequestedService> services, UUID ignoredId) {
        ZoneId zone = ZoneId.of(unit.timeZone());
        LocalDateTime start = localStart.truncatedTo(ChronoUnit.MINUTES);
        if (start.toLocalDate().isBefore(LocalDate.now(zone))) {
            throw ApiException.invalid("Escolha uma data a partir de hoje.");
        }
        Plan plan = agendas.read(unit, start.toLocalDate(), ignoredId == null ? DayAgendaReader.NONE : ignoredId)
                .plan(start.atZone(zone).toInstant(), services);
        if (!plan.fits()) {
            throw new ApiException(ErrorCode.SLOT_UNAVAILABLE, plan.problem());
        }
        return plan;
    }

    private void requireFreeClient(UUID clientId, Plan plan, UUID ignoredId, boolean allowed) {
        if (!allowed
                && appointments.isClientBusy(
                        clientId,
                        plan.startsAt(),
                        plan.endsAt(),
                        ignoredId == null ? DayAgendaReader.NONE : ignoredId)) {
            throw new ApiException(ErrorCode.CLIENT_BUSY, "Este cliente já tem outro atendimento neste horário.");
        }
    }

    private Appointment save(Appointment appointment) {
        try {
            return appointments.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(
                    ErrorCode.SLOT_UNAVAILABLE, "Este horário acabou de ser ocupado. Escolha outro.");
        }
    }

    private static AppointmentEvent event(Appointment appointment, AppointmentEventType type) {
        return new AppointmentEvent(appointment, CurrentUser.id().orElse(null), type, null, null);
    }

    private void record(String action, Appointment appointment, Map<String, AuditEntry.Change> changes) {
        audit.record(new AuditEntry(action, ENTITY_TYPE, appointment.getId(), appointment.getUnitId(), changes));
    }

    /** Sem os nomes das pessoas nem as observações, porque a auditoria não se apaga. */
    private Map<String, Object> state(Appointment appointment, UnitSummary unit) {
        Map<UUID, String> names = catalog
                .findByIds(appointment.getItems().stream()
                        .map(AppointmentItem::getServiceId)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ServiceSummary::id, ServiceSummary::name));
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("startsAt", AppointmentMapper.local(appointment.getStartsAt(), ZoneId.of(unit.timeZone())));
        state.put(
                "services",
                appointment.getItems().stream()
                        .map(item -> names.get(item.getServiceId()))
                        .toList());
        return state;
    }

    private static List<UUID> professionalsOf(Appointment appointment) {
        return appointment.getItems().stream()
                .map(AppointmentItem::getProfessionalId)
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
