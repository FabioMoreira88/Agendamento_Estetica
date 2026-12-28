package com.agendamentoestetica.professional.service;

import com.agendamentoestetica.professional.BlockedTime;
import com.agendamentoestetica.professional.BookableProfessional;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.professional.entity.Professional;
import com.agendamentoestetica.professional.entity.WorkPeriod;
import com.agendamentoestetica.professional.enums.ProfessionalBond;
import com.agendamentoestetica.professional.repository.ProfessionalRepository;
import com.agendamentoestetica.professional.repository.ScheduleBlockRepository;
import com.agendamentoestetica.professional.specification.ProfessionalFilter;
import com.agendamentoestetica.professional.specification.ScheduleBlockFilter;
import com.agendamentoestetica.shared.UnitScope;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProfessionalDirectoryService implements ProfessionalDirectory {

    private static final UnitScope EVERYWHERE = new UnitScope(true, Set.of());

    private final ProfessionalRepository professionals;
    private final ScheduleBlockRepository blocks;

    public ProfessionalDirectoryService(ProfessionalRepository professionals, ScheduleBlockRepository blocks) {
        this.professionals = professionals;
        this.blocks = blocks;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return professionals.findAllById(ids).stream()
                .collect(Collectors.toMap(Professional::getId, Professional::getName));
    }

    @Override
    public Map<UUID, ProfessionalBond> findBonds(Collection<UUID> ids) {
        return professionals.findAllById(ids).stream()
                .collect(Collectors.toMap(Professional::getId, Professional::getBond));
    }

    @Override
    public Optional<UUID> findByUser(UUID userId) {
        return professionals.findByUserId(userId).map(Professional::getId);
    }

    @Override
    public List<BookableProfessional> findBookable(UUID unitId) {
        return professionals
                .findAll(
                        new ProfessionalFilter(null, unitId, null, true).toSpecification(EVERYWHERE),
                        Sort.by("name", "id"))
                .stream()
                .map(professional -> new BookableProfessional(
                        professional.getId(),
                        professional.getName(),
                        professional.getDetails().serviceIds(),
                        WorkPeriod.weekIn(unitId, professional.getSchedule())))
                .toList();
    }

    @Override
    public List<BlockedTime> findBlocks(UUID unitId, Instant from, Instant to) {
        return blocks
                .findAll(new ScheduleBlockFilter(unitId, null, Set.of(), from, to).toSpecification(EVERYWHERE))
                .stream()
                .map(block -> new BlockedTime(block.getProfessionalId(), block.getStartsAt(), block.getEndsAt()))
                .toList();
    }
}
