package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.catalog.ResourceSummary;
import com.agendamentoestetica.professional.BlockedTime;
import com.agendamentoestetica.professional.BookableProfessional;
import com.agendamentoestetica.scheduling.dto.Plan;
import com.agendamentoestetica.scheduling.dto.PlannedItem;
import com.agendamentoestetica.scheduling.dto.RequestedService;
import com.agendamentoestetica.scheduling.dto.TimeSpan;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Retrato da agenda de uma unidade em um dia. A mesma regra mostra os horários livres e aceita a marcação.
 *
 * <p>Os serviços vêm em sequência, sem espera para o cliente. O intervalo de preparo ocupa o profissional e a sala só
 * até o próximo uso no mesmo atendimento, porque ele existe entre um cliente e outro. O serviço precisa caber no
 * horário de trabalho e fora dos bloqueios, mas o intervalo pode passar deles.
 *
 * @param professionals profissionais ativos da unidade, na ordem de preferência
 * @param professionalBusy períodos ocupados de cada profissional, em qualquer unidade
 * @param resourceBusy períodos ocupados de cada sala ou equipamento
 */
public record DayAgenda(
        ZoneId zone,
        List<BookableProfessional> professionals,
        List<BlockedTime> blocks,
        List<ResourceSummary> resources,
        Map<UUID, List<TimeSpan>> professionalBusy,
        Map<UUID, List<TimeSpan>> resourceBusy) {

    public Plan plan(Instant start, List<RequestedService> services) {
        List<PlannedItem> items = new ArrayList<>();
        Instant next = start;
        for (RequestedService service : services) {
            Instant end = next.plus(Duration.ofMinutes(service.durationMinutes()));
            Instant busyUntil = end.plus(Duration.ofMinutes(service.bufferMinutes()));
            BookableProfessional chosen = null;
            String problem = service.professionalId() == null
                    ? "Nenhum profissional que faz %s está livre neste horário.".formatted(service.name())
                    : "O profissional escolhido não atua nesta unidade.";
            for (BookableProfessional professional : candidates(service, items)) {
                String refusal = refusal(professional, service, next, end, busyUntil);
                if (refusal == null) {
                    chosen = professional;
                    break;
                }
                if (service.professionalId() != null) {
                    problem = refusal;
                }
            }
            if (chosen == null) {
                return Plan.refused(problem);
            }
            Map<UUID, Instant> reserved = new LinkedHashMap<>();
            for (UUID typeId : service.resourceTypeIds()) {
                UUID resource = freeResource(typeId, new TimeSpan(next, busyUntil), items);
                if (resource == null) {
                    return Plan.refused(
                            "Não há sala ou equipamento livre para %s neste horário.".formatted(service.name()));
                }
                reserved.put(resource, busyUntil);
            }
            items.add(new PlannedItem(service, chosen.id(), next, end, busyUntil, reserved));
            next = end;
        }
        return Plan.of(withoutInnerBuffers(items));
    }

    /** Sem escolha da pessoa, prefere quem já está atendendo este cliente. */
    private List<BookableProfessional> candidates(RequestedService service, List<PlannedItem> items) {
        if (service.professionalId() != null) {
            return professionals.stream()
                    .filter(professional -> professional.id().equals(service.professionalId()))
                    .toList();
        }
        List<BookableProfessional> able = new ArrayList<>(professionals.stream()
                .filter(professional -> professional.serviceIds().contains(service.serviceId()))
                .toList());
        if (!items.isEmpty()) {
            UUID last = items.getLast().professionalId();
            able.sort((a, b) -> Boolean.compare(b.id().equals(last), a.id().equals(last)));
        }
        return able;
    }

    private String refusal(
            BookableProfessional professional,
            RequestedService service,
            Instant start,
            Instant end,
            Instant busyUntil) {
        if (!professional.serviceIds().contains(service.serviceId())) {
            return "%s não realiza %s.".formatted(professional.name(), service.name());
        }
        if (!professional.workWeek().covers(zone, start, end)) {
            return "%s não trabalha neste horário.".formatted(professional.name());
        }
        TimeSpan attendance = new TimeSpan(start, end);
        boolean blocked = blocks.stream()
                .filter(block -> block.professionalId() == null
                        || block.professionalId().equals(professional.id()))
                .anyMatch(block -> attendance.overlaps(new TimeSpan(block.startsAt(), block.endsAt())));
        if (blocked) {
            return "A agenda de %s está bloqueada neste horário.".formatted(professional.name());
        }
        return isFree(professionalBusy, professional.id(), new TimeSpan(start, busyUntil))
                ? null
                : "%s já tem atendimento neste horário.".formatted(professional.name());
    }

    /** Prefere a sala em que o cliente já está. */
    private UUID freeResource(UUID typeId, TimeSpan span, List<PlannedItem> items) {
        List<UUID> free = resources.stream()
                .filter(resource -> resource.typeId().equals(typeId))
                .map(ResourceSummary::id)
                .filter(id -> isFree(resourceBusy, id, span))
                .toList();
        return free.stream()
                .filter(id -> items.stream().anyMatch(item -> item.resources().containsKey(id)))
                .findFirst()
                .orElse(free.isEmpty() ? null : free.getFirst());
    }

    private static boolean isFree(Map<UUID, List<TimeSpan>> busy, UUID id, TimeSpan span) {
        return busy.getOrDefault(id, List.of()).stream().noneMatch(span::overlaps);
    }

    private static List<PlannedItem> withoutInnerBuffers(List<PlannedItem> items) {
        List<PlannedItem> result = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            PlannedItem item = items.get(i);
            List<PlannedItem> later = items.subList(i + 1, items.size());
            Instant busyUntil = later.stream()
                    .filter(other -> other.professionalId().equals(item.professionalId()))
                    .map(PlannedItem::startsAt)
                    .findFirst()
                    .filter(item.busyUntil()::isAfter)
                    .orElse(item.busyUntil());
            Map<UUID, Instant> resources = new LinkedHashMap<>();
            item.resources().forEach((id, until) -> resources.put(
                    id,
                    later.stream()
                            .filter(other -> other.resources().containsKey(id))
                            .map(PlannedItem::startsAt)
                            .findFirst()
                            .filter(until::isAfter)
                            .orElse(until)));
            result.add(new PlannedItem(
                    item.service(), item.professionalId(), item.startsAt(), item.endsAt(), busyUntil, resources));
        }
        return List.copyOf(result);
    }
}
