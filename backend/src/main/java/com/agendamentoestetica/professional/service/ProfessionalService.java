package com.agendamentoestetica.professional.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.BookedTimes;
import com.agendamentoestetica.professional.WorkWeek;
import com.agendamentoestetica.professional.dto.ProfessionalDetails;
import com.agendamentoestetica.professional.dto.ProfessionalDtos;
import com.agendamentoestetica.professional.entity.Professional;
import com.agendamentoestetica.professional.entity.WorkPeriod;
import com.agendamentoestetica.professional.mapper.ProfessionalMapper;
import com.agendamentoestetica.professional.repository.ProfessionalRepository;
import com.agendamentoestetica.professional.specification.ProfessionalFilter;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfessionalService {

    private static final String ENTITY_TYPE = "professional";
    private static final Sort BY_NAME = Sort.by("name", "id");

    private final ProfessionalRepository professionals;
    private final ProfessionalAccess access;
    private final ProfessionalMapper mapper;
    private final UnitDirectory units;
    private final ServiceCatalog services;
    private final UserDirectory users;
    private final BookedTimes booked;
    private final AuditTrail audit;

    public ProfessionalService(
            ProfessionalRepository professionals,
            ProfessionalAccess access,
            ProfessionalMapper mapper,
            UnitDirectory units,
            ServiceCatalog services,
            UserDirectory users,
            BookedTimes booked,
            AuditTrail audit) {
        this.professionals = professionals;
        this.access = access;
        this.mapper = mapper;
        this.units = units;
        this.services = services;
        this.users = users;
        this.booked = booked;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProfessionalDtos.Response> list(ProfessionalFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(ProfessionalPermissions.READ);
        Page<Professional> found =
                professionals.findAll(filter.toSpecification(scope), PageRequest.of(page, size, BY_NAME));
        Map<UUID, ProfessionalDtos.Response> responses = mapper.toResponses(found.getContent());
        return PageResponse.of(found, professional -> responses.get(professional.getId()));
    }

    @Transactional(readOnly = true)
    public ProfessionalDtos.Response get(UUID id) {
        return mapper.toResponse(access.require(id, ProfessionalPermissions.READ));
    }

    @Transactional
    public ProfessionalDtos.Response create(ProfessionalDtos.CreateRequest request) {
        ProfessionalDetails details = new ProfessionalDetails(
                request.name().strip(),
                optional(request.phone()),
                optional(request.email()),
                optional(request.specialties()),
                request.userId(),
                request.bond(),
                Set.copyOf(request.unitIds()),
                request.serviceIds() == null ? Set.of() : Set.copyOf(request.serviceIds()));
        access.requireMove(Set.of(), details.unitIds());
        requireActiveUnits(details.unitIds());
        requireActiveServices(details.serviceIds());
        requireLinkable(details.userId(), null);

        Professional professional = professionals.saveAndFlush(new Professional(details));
        record("professional.created", professional, Set.of(), Map.of(), Map.of());
        return mapper.toResponse(professional);
    }

    @Transactional
    public ProfessionalDtos.Response update(UUID id, ProfessionalDtos.UpdateRequest request) {
        Professional professional = access.require(id, ProfessionalPermissions.MANAGE);
        ProfessionalDetails before = professional.getDetails();
        access.requireEdit(before.unitIds());
        professional.requireVersion(request.version());
        ProfessionalDetails after = new ProfessionalDetails(
                request.name() == null ? before.name() : request.name().strip(),
                request.phone() == null ? before.phone() : optional(request.phone()),
                request.email() == null ? before.email() : optional(request.email()),
                request.specialties() == null ? before.specialties() : optional(request.specialties()),
                request.account() == null ? before.userId() : request.account().userId(),
                request.bond() == null ? before.bond() : request.bond(),
                request.unitIds() == null ? before.unitIds() : Set.copyOf(request.unitIds()),
                request.serviceIds() == null ? before.serviceIds() : Set.copyOf(request.serviceIds()));
        access.requireMove(before.unitIds(), after.unitIds());
        requireActiveUnits(added(before.unitIds(), after.unitIds()));
        requireActiveServices(added(before.serviceIds(), after.serviceIds()));
        if (after.userId() != null && !after.userId().equals(before.userId())) {
            requireLinkable(after.userId(), id);
        }
        boolean leaves = professional.isActive() && Boolean.FALSE.equals(request.active());
        requireNoBookings(id, leaves ? before.unitIds() : added(after.unitIds(), before.unitIds()));

        Map<String, Object> personalBefore = ProfessionalMapper.personalState(professional);
        Map<String, Object> workBefore = mapper.workState(professional);
        professional.update(after);
        professional.setActive(request.active() == null ? professional.isActive() : request.active());
        professionals.flush();
        record("professional.updated", professional, before.unitIds(), personalBefore, workBefore);
        return mapper.toResponse(professional);
    }

    /** Troca os horários em uma unidade. Os das outras ficam como estão, mas não podem coincidir com os novos. */
    @Transactional
    public ProfessionalDtos.Response updateSchedule(UUID id, ProfessionalDtos.ScheduleRequest request) {
        UUID unitId = request.unitId();
        Professional professional = access.require(id, ProfessionalPermissions.MANAGE);
        ProfessionalAccess.requireUnits(ProfessionalPermissions.MANAGE, Set.of(unitId));
        if (!professional.getDetails().unitIds().contains(unitId)) {
            throw ApiException.invalid("Este profissional não atua nesta unidade.");
        }
        professional.requireVersion(request.version());
        List<WorkPeriod> periods = request.periods().stream()
                .map(period -> new WorkPeriod(unitId, period.day(), period.startsAt(), period.endsAt()))
                .toList();
        requireValid(periods);
        List<WorkPeriod> before = professional.getSchedule();
        requireNoOverlap(
                periods,
                before.stream()
                        .filter(period -> !period.unitId().equals(unitId))
                        .toList());

        professional.setSchedule(unitId, new HashSet<>(periods));
        professionals.flush();
        Map<String, AuditEntry.Change> changes = AuditChanges.between(
                Map.of("schedule", scheduleIn(unitId, before)),
                Map.of("schedule", scheduleIn(unitId, professional.getSchedule())));
        if (!changes.isEmpty()) {
            audit.record(new AuditEntry("professional.schedule_changed", ENTITY_TYPE, id, unitId, changes));
        }
        return mapper.toResponse(professional).withAffected(countOutside(professional, unitId));
    }

    /** Agendamentos futuros que ficaram fora do horário de trabalho. */
    private long countOutside(Professional professional, UUID unitId) {
        ZoneId zone = ZoneId.of(units.findByIds(List.of(unitId)).getFirst().timeZone());
        WorkWeek week = WorkPeriod.weekIn(unitId, professional.getSchedule());
        return booked.findUpcoming(unitId, professional.getId(), Instant.now()).stream()
                .filter(booking -> !week.covers(zone, booking.startsAt(), booking.endsAt()))
                .map(BookedTimes.BookedTime::appointmentId)
                .distinct()
                .count();
    }

    /** Quem sai de uma unidade ou é desativado não pode deixar clientes marcados sem atendimento. */
    private void requireNoBookings(UUID id, Set<UUID> unitIds) {
        Instant now = Instant.now();
        if (unitIds.stream()
                .anyMatch(unitId -> !booked.findUpcoming(unitId, id, now).isEmpty())) {
            throw ApiException.conflict(
                    "Este profissional tem agendamentos futuros. Remarque ou cancele cada um antes.");
        }
    }

    private static List<String> scheduleIn(UUID unitId, List<WorkPeriod> schedule) {
        return ProfessionalMapper.scheduleState(
                schedule.stream().filter(period -> period.unitId().equals(unitId)).toList());
    }

    private static void requireValid(List<WorkPeriod> periods) {
        for (WorkPeriod period : periods) {
            if (!period.startsAt().isBefore(period.endsAt())) {
                throw ApiException.invalid("O início de cada período precisa ser antes do fim.");
            }
            if (!isWholeMinute(period.startsAt()) || !isWholeMinute(period.endsAt())) {
                throw ApiException.invalid("Informe os horários em horas e minutos.");
            }
        }
    }

    private static boolean isWholeMinute(LocalTime time) {
        return time.equals(time.truncatedTo(ChronoUnit.MINUTES));
    }

    private static void requireNoOverlap(List<WorkPeriod> periods, List<WorkPeriod> elsewhere) {
        for (int i = 0; i < periods.size(); i++) {
            WorkPeriod period = periods.get(i);
            if (periods.subList(i + 1, periods.size()).stream().anyMatch(period::overlaps)) {
                throw ApiException.invalid("Há períodos sobrepostos no mesmo dia.");
            }
            if (elsewhere.stream().anyMatch(period::overlaps)) {
                throw ApiException.conflict("Este profissional já trabalha em outra unidade em um destes horários.");
            }
        }
    }

    private void requireActiveUnits(Set<UUID> ids) {
        if (units.findByIds(ids).stream().filter(UnitSummary::active).count() != ids.size()) {
            throw ApiException.invalid("Escolha unidades ativas.");
        }
    }

    private void requireActiveServices(Set<UUID> ids) {
        if (services.findByIds(ids).stream().filter(ServiceSummary::active).count() != ids.size()) {
            throw ApiException.invalid("Escolha serviços ativos.");
        }
    }

    private void requireLinkable(UUID userId, UUID ownId) {
        if (userId == null) {
            return;
        }
        if (users.findVisibleStaff(userId).isEmpty()) {
            throw ApiException.invalid("Escolha um usuário ativo da equipe.");
        }
        professionals
                .findByUserId(userId)
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw ApiException.conflict("Este usuário já está ligado a outro profissional.");
                });
    }

    private void record(
            String action,
            Professional professional,
            Set<UUID> unitsBefore,
            Map<String, Object> personalBefore,
            Map<String, Object> workBefore) {
        Map<String, AuditEntry.Change> changes = new LinkedHashMap<>(AuditChanges.withoutValues(
                AuditChanges.between(personalBefore, ProfessionalMapper.personalState(professional))));
        changes.putAll(AuditChanges.between(workBefore, mapper.workState(professional)));
        if (!changes.isEmpty()) {
            Set<UUID> involved = new HashSet<>(unitsBefore);
            involved.addAll(professional.getDetails().unitIds());
            audit.record(new AuditEntry(action, ENTITY_TYPE, professional.getId(), single(involved), changes));
        }
    }

    /** Se tudo acontece em uma só unidade, o registro pertence a ela e o gerente de lá pode consultá-lo. */
    private static UUID single(Set<UUID> unitIds) {
        return unitIds.size() == 1 ? unitIds.iterator().next() : null;
    }

    private static Set<UUID> added(Set<UUID> before, Set<UUID> after) {
        return after.stream().filter(id -> !before.contains(id)).collect(Collectors.toSet());
    }

    private static String optional(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
