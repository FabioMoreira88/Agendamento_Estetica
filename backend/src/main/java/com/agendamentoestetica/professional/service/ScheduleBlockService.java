package com.agendamentoestetica.professional.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.BookedTimes;
import com.agendamentoestetica.professional.dto.ScheduleBlockDtos;
import com.agendamentoestetica.professional.entity.Professional;
import com.agendamentoestetica.professional.entity.ScheduleBlock;
import com.agendamentoestetica.professional.repository.ProfessionalRepository;
import com.agendamentoestetica.professional.repository.ScheduleBlockRepository;
import com.agendamentoestetica.professional.specification.ScheduleBlockFilter;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScheduleBlockService {

    private static final Sort BY_START = Sort.by("startsAt", "id");
    private static final int MAX_DAYS = 366;

    private final ScheduleBlockRepository blocks;
    private final ProfessionalRepository professionals;
    private final ProfessionalAccess access;
    private final UnitDirectory units;
    private final BookedTimes booked;
    private final AuditTrail audit;

    public ScheduleBlockService(
            ScheduleBlockRepository blocks,
            ProfessionalRepository professionals,
            ProfessionalAccess access,
            UnitDirectory units,
            BookedTimes booked,
            AuditTrail audit) {
        this.blocks = blocks;
        this.professionals = professionals;
        this.access = access;
        this.units = units;
        this.booked = booked;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<ScheduleBlockDtos.Response> list(
            UUID unitId, UUID professionalId, Instant from, Instant to, int page, int size) {
        Optional<Professional> own = access.findOwn().filter(found -> found.getId().equals(professionalId));
        UnitScope scope =
                own.isPresent() ? UnitScope.EVERYWHERE : CurrentUser.requireScope(ProfessionalPermissions.READ);
        Set<UUID> professionalUnits = professionalId == null
                ? Set.of()
                : own.orElseGet(() -> access.require(professionalId, ProfessionalPermissions.READ))
                        .getDetails()
                        .unitIds();
        Page<ScheduleBlock> found = blocks.findAll(
                new ScheduleBlockFilter(unitId, professionalId, professionalUnits, from, to).toSpecification(scope),
                PageRequest.of(page, size, BY_START));
        Map<UUID, UnitSummary> unitsById =
                units
                        .findByIds(found.stream().map(ScheduleBlock::getUnitId).collect(Collectors.toSet()))
                        .stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        Map<UUID, String> names =
                professionals
                        .findAllById(found.stream()
                                .map(ScheduleBlock::getProfessionalId)
                                .filter(Objects::nonNull)
                                .collect(Collectors.toSet()))
                        .stream()
                        .collect(Collectors.toMap(Professional::getId, Professional::getName));
        return PageResponse.of(
                found,
                block -> toResponse(block, unitsById.get(block.getUnitId()), names.get(block.getProfessionalId()), null));
    }

    @Transactional
    public ScheduleBlockDtos.Response create(ScheduleBlockDtos.CreateRequest request) {
        UUID unitId = request.unitId();
        if (!canBlock(unitId, request.professionalId())) {
            throw ApiException.forbidden("Você não tem permissão para bloquear esta agenda.");
        }
        UnitSummary unit = units.findByIds(List.of(unitId)).stream()
                .filter(UnitSummary::active)
                .findFirst()
                .orElseThrow(() -> ApiException.invalid("Escolha uma unidade ativa."));
        Professional professional = request.professionalId() == null
                ? null
                : professionals
                        .findById(request.professionalId())
                        .filter(found -> found.getDetails().unitIds().contains(unitId))
                        .orElseThrow(() -> ApiException.invalid("Escolha um profissional que atue nesta unidade."));

        LocalDateTime startsAt = request.startsAt().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime endsAt = request.endsAt().truncatedTo(ChronoUnit.MINUTES);
        if (!startsAt.isBefore(endsAt)) {
            throw ApiException.invalid("O início precisa ser antes do fim.");
        }
        if (startsAt.plusDays(MAX_DAYS).isBefore(endsAt)) {
            throw ApiException.invalid("Um bloqueio dura no máximo um ano.");
        }
        ZoneId zone = ZoneId.of(unit.timeZone());
        ScheduleBlock block = blocks.saveAndFlush(new ScheduleBlock(
                unitId,
                request.professionalId(),
                startsAt.atZone(zone).toInstant(),
                endsAt.atZone(zone).toInstant(),
                request.reason() == null || request.reason().isBlank()
                        ? null
                        : request.reason().strip()));
        record("block_created", block, zone);
        long affected = booked.findUpcoming(unitId, request.professionalId(), block.getStartsAt()).stream()
                .filter(booking -> booking.startsAt().isBefore(block.getEndsAt()))
                .map(BookedTimes.BookedTime::appointmentId)
                .distinct()
                .count();
        return toResponse(block, unit, professional == null ? null : professional.getName(), affected);
    }

    @Transactional
    public void delete(UUID id) {
        ScheduleBlock block = blocks.findById(id)
                .filter(found -> canBlock(found.getUnitId(), found.getProfessionalId()))
                .orElseThrow(() -> ApiException.notFound("Bloqueio não encontrado."));
        UnitSummary unit = units.findByIds(List.of(block.getUnitId())).getFirst();
        blocks.delete(block);
        record("block_deleted", block, ZoneId.of(unit.timeZone()));
    }

    /** @param professionalId nulo para a unidade inteira, que o profissional não fecha */
    private boolean canBlock(UUID unitId, UUID professionalId) {
        if (CurrentUser.scopeOf(ProfessionalPermissions.MANAGE_BLOCKS).includes(unitId)) {
            return true;
        }
        return professionalId != null
                && CurrentUser.scopeOf(ProfessionalPermissions.OWN_BLOCKS).includes(unitId)
                && access.findOwn().map(Professional::getId).filter(professionalId::equals).isPresent();
    }

    /**
     * O registro fica no nome do profissional ou da unidade, porque o bloqueio pode ser apagado. O motivo não vai para
     * a auditoria: ele pode falar da vida da pessoa, e a auditoria não se apaga.
     */
    private void record(String event, ScheduleBlock block, ZoneId zone) {
        boolean wholeUnit = block.getProfessionalId() == null;
        String entityType = wholeUnit ? "unit" : "professional";
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("startsAt", local(block.getStartsAt(), zone));
        state.put("endsAt", local(block.getEndsAt(), zone));
        audit.record(new AuditEntry(
                entityType + "." + event,
                entityType,
                wholeUnit ? block.getUnitId() : block.getProfessionalId(),
                block.getUnitId(),
                AuditChanges.created(state)));
    }

    private static ScheduleBlockDtos.Response toResponse(
            ScheduleBlock block, UnitSummary unit, String professional, Long affected) {
        ZoneId zone = ZoneId.of(unit.timeZone());
        return new ScheduleBlockDtos.Response(
                block.getId(),
                unit,
                block.getProfessionalId() == null
                        ? null
                        : new ScheduleBlockDtos.ProfessionalReference(block.getProfessionalId(), professional),
                local(block.getStartsAt(), zone),
                local(block.getEndsAt(), zone),
                block.getReason(),
                affected);
    }

    private static String local(Instant instant, ZoneId zone) {
        return LocalDateTime.ofInstant(instant, zone).toString();
    }
}
