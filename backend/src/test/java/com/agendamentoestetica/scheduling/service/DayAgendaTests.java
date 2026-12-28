package com.agendamentoestetica.scheduling.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agendamentoestetica.catalog.ResourceSummary;
import com.agendamentoestetica.professional.BlockedTime;
import com.agendamentoestetica.professional.BookableProfessional;
import com.agendamentoestetica.professional.WorkWeek;
import com.agendamentoestetica.scheduling.dto.Plan;
import com.agendamentoestetica.scheduling.dto.PlannedItem;
import com.agendamentoestetica.scheduling.dto.RequestedService;
import com.agendamentoestetica.scheduling.dto.TimeSpan;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DayAgendaTests {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 4);
    private static final UUID FACIAL = UUID.randomUUID();
    private static final UUID MASSAGE = UUID.randomUUID();
    private static final UUID ROOM_TYPE = UUID.randomUUID();

    private final BookableProfessional ana = professional("Ana", FACIAL, MASSAGE);
    private final BookableProfessional bia = professional("Bia", MASSAGE);
    private final ResourceSummary room1 = new ResourceSummary(UUID.randomUUID(), "Sala 1", ROOM_TYPE);
    private final ResourceSummary room2 = new ResourceSummary(UUID.randomUUID(), "Sala 2", ROOM_TYPE);
    private final Map<UUID, List<TimeSpan>> professionalBusy = new HashMap<>();
    private final Map<UUID, List<TimeSpan>> resourceBusy = new HashMap<>();

    @Test
    void serviceFitsUpToTheEndOfThePeriod() {
        assertThat(plan("11:00", facial(ana)).fits()).isTrue();
        assertThat(plan("11:15", facial(ana)).problem()).isEqualTo("Ana não trabalha neste horário.");
        assertThat(plan("08:45", facial(ana)).fits()).isFalse();
        // Dois períodos encostados contam como um só, mas o almoço não.
        assertThat(plan("14:30", facial(ana)).fits()).isTrue();
    }

    @Test
    void bufferMayPassTheEndOfTheShiftButNotAnotherAppointment() {
        professionalBusy.put(ana.id(), List.of(span("10:00", "11:00")));
        // Uma hora de serviço e 15 minutos de preparo.
        assertThat(plan("09:00", facial(ana)).problem()).isEqualTo("Ana já tem atendimento neste horário.");
        assertThat(plan("11:00", facial(ana)).items().getFirst().busyUntil()).isEqualTo(at("12:15"));
    }

    @Test
    void blocksOfTheUnitAndOfTheProfessionalStopTheService() {
        BlockedTime forAna = new BlockedTime(ana.id(), at("09:00"), at("10:00"));
        BlockedTime forAll = new BlockedTime(null, at("16:00"), at("17:00"));
        DayAgenda agenda = agenda(List.of(forAna, forAll));
        assertThat(agenda.plan(at("09:30"), List.of(massage(ana))).problem())
                .isEqualTo("A agenda de Ana está bloqueada neste horário.");
        assertThat(agenda.plan(at("09:00"), List.of(massage(bia))).fits()).isTrue();
        assertThat(agenda.plan(at("15:30"), List.of(massage(bia))).fits()).isFalse();
        // O intervalo pode entrar no bloqueio.
        assertThat(agenda.plan(at("15:00"), List.of(facial(ana))).fits()).isTrue();
    }

    @Test
    void servicesFollowEachOtherWithoutTheInnerBuffer() {
        Plan plan = plan("09:00", facial(ana), massage(ana));
        assertThat(plan.items().get(0).busyUntil()).isEqualTo(at("10:00"));
        assertThat(plan.items().get(1).startsAt()).isEqualTo(at("10:00"));
        assertThat(plan.items().get(1).busyUntil()).isEqualTo(at("11:15"));
        assertThat(plan.endsAt()).isEqualTo(at("11:00"));

        // Com outra pessoa no segundo serviço, a primeira ainda tem o seu intervalo.
        Plan split = plan("09:00", facial(ana), massage(bia));
        assertThat(split.items().get(0).busyUntil()).isEqualTo(at("10:15"));
    }

    @Test
    void anyProfessionalPrefersWhoIsAlreadyAttending() {
        assertThat(plan("09:00", massage(bia), massage(null)).items())
                .extracting(PlannedItem::professionalId)
                .containsExactly(bia.id(), bia.id());
        professionalBusy.put(ana.id(), List.of(span("09:00", "18:00")));
        assertThat(plan("09:00", massage(null)).items().getFirst().professionalId())
                .isEqualTo(bia.id());
        assertThat(plan("09:00", facial(null)).problem()).startsWith("Nenhum profissional");
    }

    @Test
    void onlyWhoPerformsTheServiceInTheUnit() {
        assertThat(plan("09:00", facial(bia)).problem()).isEqualTo("Bia não realiza Facial.");
        assertThat(plan("09:00", service(FACIAL, "Facial", UUID.randomUUID(), Set.of())).problem())
                .isEqualTo("O profissional escolhido não atua nesta unidade.");
    }

    @Test
    void choosesAFreeRoomAndKeepsTheClientInIt() {
        RequestedService inRoom = service(MASSAGE, "Massagem", ana.id(), Set.of(ROOM_TYPE));
        resourceBusy.put(room1.id(), List.of(span("09:00", "10:00")));
        Plan plan = plan("09:00", inRoom, inRoom);
        assertThat(plan.items().get(0).resources()).containsExactly(Map.entry(room2.id(), at("10:00")));
        // A sala 1 já está livre, mas o cliente continua na 2.
        assertThat(plan.items().get(1).resources()).containsExactly(Map.entry(room2.id(), at("11:15")));

        resourceBusy.put(room2.id(), List.of(span("09:30", "10:00")));
        assertThat(plan("09:00", inRoom).problem()).startsWith("Não há sala ou equipamento livre");
    }

    private Plan plan(String time, RequestedService... services) {
        return agenda(List.of()).plan(at(time), List.of(services));
    }

    private DayAgenda agenda(List<BlockedTime> blocks) {
        return new DayAgenda(
                ZONE, List.of(ana, bia), blocks, List.of(room1, room2), professionalBusy, resourceBusy);
    }

    private static RequestedService facial(BookableProfessional professional) {
        return service(FACIAL, "Facial", professional == null ? null : professional.id(), Set.of());
    }

    private static RequestedService massage(BookableProfessional professional) {
        return service(MASSAGE, "Massagem", professional == null ? null : professional.id(), Set.of());
    }

    private static RequestedService service(UUID id, String name, UUID professionalId, Set<UUID> resourceTypes) {
        return new RequestedService(id, name, 60, 15, BigDecimal.TEN, resourceTypes, professionalId);
    }

    /** Segunda-feira, das 9h às 12h e das 13h às 18h, com o segundo período partido às 15h. */
    private static BookableProfessional professional(String name, UUID... services) {
        return new BookableProfessional(
                UUID.randomUUID(),
                name,
                Set.of(services),
                new WorkWeek(List.of(period("15:00", "18:00"), period("09:00", "12:00"), period("13:00", "15:00"))));
    }

    private static WorkWeek.Period period(String from, String to) {
        return new WorkWeek.Period(DayOfWeek.MONDAY, LocalTime.parse(from), LocalTime.parse(to));
    }

    private static TimeSpan span(String from, String to) {
        return new TimeSpan(at(from), at(to));
    }

    private static Instant at(String time) {
        return MONDAY.atTime(LocalTime.parse(time)).atZone(ZONE).toInstant();
    }
}
