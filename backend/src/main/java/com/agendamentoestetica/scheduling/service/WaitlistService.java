package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.BookableService;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.BookableProfessional;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.scheduling.dto.AppointmentDtos;
import com.agendamentoestetica.scheduling.dto.RequestedService;
import com.agendamentoestetica.scheduling.dto.WaitlistDtos;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.entity.WaitlistEntry;
import com.agendamentoestetica.scheduling.mapper.AppointmentMapper;
import com.agendamentoestetica.scheduling.repository.WaitlistRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A lista só sugere quem chamar. Nada é marcado sozinho. */
@Service
public class WaitlistService {

    private static final Sort BY_ARRIVAL = Sort.by("createdAt", "id");
    private static final Duration STEP = Duration.ofMinutes(15);

    private final WaitlistRepository waitlist;
    private final AppointmentAccess access;
    private final AvailabilityService availability;
    private final DayAgendaReader agendas;
    private final ClientDirectory clients;
    private final ServiceCatalog catalog;
    private final ProfessionalDirectory professionals;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public WaitlistService(
            WaitlistRepository waitlist,
            AppointmentAccess access,
            AvailabilityService availability,
            DayAgendaReader agendas,
            ClientDirectory clients,
            ServiceCatalog catalog,
            ProfessionalDirectory professionals,
            UnitDirectory units,
            AuditTrail audit) {
        this.waitlist = waitlist;
        this.access = access;
        this.availability = availability;
        this.agendas = agendas;
        this.clients = clients;
        this.catalog = catalog;
        this.professionals = professionals;
        this.units = units;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<WaitlistDtos.Response> list(UUID unitId, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(AppointmentAccess.MANAGE);
        Set<UUID> unitIds = scope.unitIds();
        if (unitId != null) {
            unitIds = scope.includes(unitId) ? Set.of(unitId) : Set.of();
        }
        Page<WaitlistEntry> found = waitlist.search(
                scope.everywhere() && unitId == null, unitIds, PageRequest.of(page, size, BY_ARRIVAL));
        Map<UUID, WaitlistDtos.Response> responses = toResponses(found.getContent());
        return PageResponse.of(found, entry -> responses.get(entry.getId()));
    }

    /** Quem cabe no horário que um cancelamento ou uma falta liberou, por ordem de chegada. */
    @Transactional(readOnly = true)
    public List<WaitlistDtos.Match> findMatches(UUID appointmentId) {
        Appointment freed = access.require(appointmentId);
        AppointmentAccess.requireManage(freed.getUnitId());
        if (freed.getStatus().occupiesTime()) {
            throw ApiException.conflict("Este agendamento ainda ocupa o horário.");
        }
        UnitSummary unit = units.findByIds(List.of(freed.getUnitId())).getFirst();
        ZoneId zone = ZoneId.of(unit.timeZone());
        LocalDate date = LocalDate.ofInstant(freed.getStartsAt(), zone);
        List<WaitlistEntry> waiting = waitlist.findWaitingFor(unit.id(), date);
        if (waiting.isEmpty()) {
            return List.of();
        }
        DayAgenda agenda = agendas.read(unit, date, DayAgendaReader.NONE);
        Map<UUID, BookableService> services = catalog
                .findBookable(
                        waiting.stream().map(WaitlistEntry::getServiceId).collect(Collectors.toSet()))
                .stream()
                .filter(BookableService::active)
                .collect(Collectors.toMap(BookableService::id, Function.identity()));
        Map<UUID, WaitlistDtos.Response> responses = toResponses(waiting);
        return waiting.stream()
                .flatMap(entry -> firstFit(entry, services.get(entry.getServiceId()), freed, agenda)
                        .map(start -> new WaitlistDtos.Match(
                                responses.get(entry.getId()), AppointmentMapper.local(start, zone)))
                        .stream())
                .toList();
    }

    private static Optional<Instant> firstFit(
            WaitlistEntry entry, BookableService service, Appointment freed, DayAgenda agenda) {
        if (service == null) {
            return Optional.empty();
        }
        List<RequestedService> requested = List.of(RequestedService.of(service, entry.getProfessionalId()));
        Instant now = Instant.now();
        return Stream.iterate(
                        freed.getStartsAt(), start -> start.isBefore(freed.getEndsAt()), start -> start.plus(STEP))
                .filter(start -> !start.isBefore(now))
                .filter(start -> entry.getDayPeriod().includes(LocalTime.ofInstant(start, agenda.zone())))
                .filter(start -> agenda.plan(start, requested).fits())
                .findFirst();
    }

    @Transactional
    public WaitlistDtos.Response create(WaitlistDtos.CreateRequest request) {
        AppointmentAccess.requireManage(request.unitId());
        UnitSummary unit = availability.requireActiveUnit(request.unitId());
        if (clients.findByIds(List.of(request.clientId())).stream().noneMatch(ClientSummary::active)) {
            throw ApiException.invalid("Escolha um cliente ativo.");
        }
        availability.toRequested(
                List.of(new AppointmentDtos.ServiceChoice(request.serviceId(), request.professionalId())), List.of());
        if (request.professionalId() != null) {
            requireAble(request.professionalId(), request.serviceId(), unit.id());
        }
        if (request.lastDate().isBefore(request.firstDate())) {
            throw ApiException.invalid("O último dia não pode ser antes do primeiro.");
        }
        if (request.lastDate().isBefore(LocalDate.now(ZoneId.of(unit.timeZone())))) {
            throw ApiException.invalid("Escolha uma data a partir de hoje.");
        }
        String notes = request.notes() == null || request.notes().isBlank()
                ? null
                : request.notes().strip();
        WaitlistEntry entry = waitlist.saveAndFlush(new WaitlistEntry(request, notes));
        record("client.waitlist_added", entry);
        return toResponses(List.of(entry)).get(entry.getId());
    }

    @Transactional
    public void delete(UUID id) {
        UnitScope scope = CurrentUser.requireScope(AppointmentAccess.MANAGE);
        WaitlistEntry entry = waitlist.findById(id)
                .filter(found -> scope.includes(found.getUnitId()))
                .orElseThrow(() -> ApiException.notFound("Pedido não encontrado na lista de espera."));
        waitlist.delete(entry);
        record("client.waitlist_removed", entry);
    }

    private void requireAble(UUID professionalId, UUID serviceId, UUID unitId) {
        boolean able = professionals.findBookable(unitId).stream()
                .filter(professional -> professional.id().equals(professionalId))
                .map(BookableProfessional::serviceIds)
                .anyMatch(services -> services.contains(serviceId));
        if (!able) {
            throw ApiException.invalid("Escolha um profissional que faça este serviço na unidade.");
        }
    }

    private void record(String action, WaitlistEntry entry) {
        String service =
                catalog.findByIds(List.of(entry.getServiceId())).getFirst().name();
        audit.record(new AuditEntry(
                action,
                "client",
                entry.getClientId(),
                entry.getUnitId(),
                AuditChanges.created(Map.of("services", List.of(service)))));
    }

    private Map<UUID, WaitlistDtos.Response> toResponses(List<WaitlistEntry> entries) {
        Map<UUID, UnitSummary> unitsById =
                units.findByIds(ids(entries, WaitlistEntry::getUnitId)).stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        Map<UUID, ClientSummary> clientsById =
                clients.findByIds(ids(entries, WaitlistEntry::getClientId)).stream()
                        .collect(Collectors.toMap(ClientSummary::id, Function.identity()));
        Map<UUID, String> services =
                catalog.findByIds(ids(entries, WaitlistEntry::getServiceId)).stream()
                        .collect(Collectors.toMap(ServiceSummary::id, ServiceSummary::name));
        Map<UUID, String> names = professionals.findNames(ids(entries, WaitlistEntry::getProfessionalId));
        return entries.stream()
                .collect(Collectors.toMap(WaitlistEntry::getId, entry -> {
                    ClientSummary client = clientsById.get(entry.getClientId());
                    UUID professionalId = entry.getProfessionalId();
                    return new WaitlistDtos.Response(
                            entry.getId(),
                            unitsById.get(entry.getUnitId()),
                            new AppointmentDtos.ClientResponse(client.id(), client.name(), client.phone()),
                            new AppointmentDtos.Reference(entry.getServiceId(), services.get(entry.getServiceId())),
                            professionalId == null
                                    ? null
                                    : new AppointmentDtos.Reference(professionalId, names.get(professionalId)),
                            entry.getFirstDate(),
                            entry.getLastDate(),
                            entry.getDayPeriod(),
                            entry.getNotes(),
                            entry.getCreatedAt());
                }));
    }

    private static Set<UUID> ids(List<WaitlistEntry> entries, Function<WaitlistEntry, UUID> field) {
        return entries.stream().map(field).filter(Objects::nonNull).collect(Collectors.toSet());
    }
}
