package com.agendamentoestetica.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class AppointmentApiTests {

    private static final String[] ADMIN = {
        "ROLE_ADMIN",
        "appointment:read",
        "appointment:manage",
        "client:read",
        "client:manage",
        "professional:read",
        "professional:manage",
        "schedule-block:manage",
        "catalog:read",
        "catalog:manage",
        "resource:manage",
        "unit:manage",
        "user:read",
        "user:manage",
        "audit:read"
    };
    private static final String APPOINTMENTS = "/api/v1/appointments";
    private static final String AVAILABILITY = "/api/v1/availability";
    private static final String WAITLIST = "/api/v1/waitlist";
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate TODAY = LocalDate.now(ZONE);
    /** Sempre em outro dia da semana, para não misturar os horários de trabalho com os de hoje. */
    private static final LocalDate DAY = TODAY.plusDays(8);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String actorId;
    private String unit;
    private String facial;
    private String massage;
    private String ana;
    private String bia;
    private String client;

    /** Facial: 60 minutos mais 15, com sala. Massagem: 30 minutos. Há uma sala só. Ana faz as duas, Bia a massagem. */
    @BeforeEach
    void prepare() throws Exception {
        actorId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unit = createUnit();
        String category = create("/api/v1/service-categories", "{'name': '%s'}".formatted(unique("Categoria")));
        String roomType = create("/api/v1/resource-types", "{'name': '%s'}".formatted(unique("Sala")));
        create(
                "/api/v1/resources",
                "{'name': 'Sala 1', 'unitId': '%s', 'typeId': '%s'}".formatted(unit, roomType));
        facial = create("/api/v1/services", """
                {'name': '%s', 'categoryId': '%s', 'durationMinutes': 60, 'bufferMinutes': 15, 'price': 150,
                 'resourceTypeIds': ['%s']}""".formatted(unique("Facial"), category, roomType));
        massage = create(
                "/api/v1/services",
                "{'name': '%s', 'categoryId': '%s', 'durationMinutes': 30, 'price': 80.50}"
                        .formatted(unique("Massagem"), category));
        ana = createProfessional("Ana", null, facial, massage);
        bia = createProfessional("Bia", null, massage);
        client = createClient("Clara");
    }

    @Test
    void showsAndBooksFreeSlots() throws Exception {
        sendJson(post(AVAILABILITY), availability(DAY, item(facial, null), item(massage, bia)), ADMIN)
                .andExpect(status().isOk())
                // Das 9h às 12h, com 90 minutos em sequência.
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].startsAt").value(DAY + "T09:00"))
                .andExpect(jsonPath("$[0].endsAt").value(DAY + "T10:30"))
                .andExpect(jsonPath("$[0].professionals[0].name").value("Ana"))
                .andExpect(jsonPath("$[0].professionals[1].name").value("Bia"));

        String id = create(APPOINTMENTS, booking(client, "09:00", item(facial, ana), item(massage, bia)));
        send(get(APPOINTMENTS + "/" + id), ADMIN)
                .andExpect(jsonPath("$.appointment.status").value("PENDING"))
                .andExpect(jsonPath("$.appointment.client.name").value("Clara"))
                .andExpect(jsonPath("$.appointment.client.phone").exists())
                .andExpect(jsonPath("$.appointment.items[0].resources[0]").value("Sala 1"))
                .andExpect(jsonPath("$.appointment.items[1].startsAt").value(DAY + "T10:00"))
                .andExpect(jsonPath("$.appointment.totalPrice").value(230.5))
                .andExpect(jsonPath("$.history.length()").value(1));

        // A sala fica ocupada até as 10h15.
        sendJson(post(AVAILABILITY), availability(DAY, item(facial, ana)), ADMIN)
                .andExpect(jsonPath("$[0].startsAt").value(DAY + "T10:15"));
        sendJson(post(APPOINTMENTS), booking(createClient("Outra"), "10:00", item(massage, ana)), ADMIN)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SLOT_UNAVAILABLE"));

        send(get("/api/v1/audit-logs").param("entityId", id), ADMIN)
                .andExpect(jsonPath("$.items[0].action").value("appointment.created"))
                .andExpect(jsonPath("$.items[0].entityName").value("Clara"));
    }

    @Test
    void refusesInvalidBookings() throws Exception {
        String other = createUnit();
        String[] invalid = {
            booking(UUID.randomUUID().toString(), "09:00", item(massage, ana)),
            booking(client, "09:00", item(UUID.randomUUID().toString(), ana)),
            booking(client, "09:00"),
            booking(client, TODAY.minusDays(1), "09:00", item(massage, ana))
        };
        for (String json : invalid) {
            sendJson(post(APPOINTMENTS), json, ADMIN).andExpect(status().isBadRequest());
        }
        String[] unavailable = {
            booking(client, "08:00", item(massage, ana)),
            booking(client, "09:00", item(facial, bia)),
            booking(client, "09:00", item(massage, ana)).replace(unit, other)
        };
        for (String json : unavailable) {
            sendJson(post(APPOINTMENTS), json, ADMIN).andExpect(status().isConflict());
        }
    }

    @Test
    void warnsWhenTheClientHasAnotherAppointment() throws Exception {
        create(APPOINTMENTS, booking(client, "09:00", item(massage, ana)));
        String json = booking(client, "09:00", item(massage, bia));
        sendJson(post(APPOINTMENTS), json, ADMIN)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLIENT_BUSY"));
        create(APPOINTMENTS, json.replace("{'unitId'", "{'allowClientOverlap': true, 'unitId'"));
    }

    @Test
    void onlyOneOfManySimultaneousBookingsWins() throws Exception {
        List<String> requests = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            requests.add(booking(createClient("Cliente " + i), "09:00", item(facial, ana)));
        }
        List<Integer> statuses = inParallel(requests.stream()
                .<Callable<Integer>>map(json -> () -> statusOf(json))
                .toList());
        assertThat(statuses).containsOnlyOnce(201).filteredOn(code -> code != 201).containsOnly(409);
    }

    @Test
    void simultaneousBookingsInTwoUnitsDoNotShareTheProfessional() throws Exception {
        String second = createUnit();
        sendJson(patch("/api/v1/professionals/" + ana), "{'version': 1, 'unitIds': ['%s', '%s']}"
                        .formatted(unit, second), ADMIN)
                .andExpect(status().isOk());
        // Mesmo horário nas duas unidades não é possível no cadastro, então a segunda fica à tarde.
        setSchedule(ana, second, 2, "12:00", "18:00");
        create(APPOINTMENTS, booking(client, "11:00", item(facial, ana)));
        // O intervalo do atendimento da manhã vai até as 12h15 e vale também na outra unidade.
        sendJson(
                        post(APPOINTMENTS),
                        booking(createClient("Dora"), "12:00", item(massage, ana)).replace(unit, second),
                        ADMIN)
                .andExpect(status().isConflict());
        create(APPOINTMENTS, booking(createClient("Eva"), "12:15", item(massage, ana)).replace(unit, second));
    }

    @Test
    void databaseRefusesOverlappingItems() throws Exception {
        String id = create(APPOINTMENTS, booking(client, "09:00", item(facial, ana)));
        String copy = """
                INSERT INTO appointment_item
                SELECT gen_random_uuid(), appointment_id, 1, service_id, professional_id, price, duration_minutes,
                       buffer_minutes, starts_at + interval '30 minutes', ends_at + interval '30 minutes',
                       busy_until + interval '30 minutes', ?
                FROM appointment_item WHERE appointment_id = ?::uuid""";
        assertThatThrownBy(() -> jdbc.update(copy, true, id)).isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update(copy, false, id);
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO appointment_item_resource
                SELECT i.id, r.resource_id, i.starts_at, i.busy_until, true
                FROM appointment_item i, appointment_item_resource r
                JOIN appointment_item booked ON booked.id = r.item_id
                WHERE i.appointment_id = ?::uuid AND booked.appointment_id = i.appointment_id AND i.id <> booked.id""", id))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("appointment_item_resource_free");
    }

    @Test
    void reschedulesKeepingTheOldPrice() throws Exception {
        String id = create(APPOINTMENTS, booking(client, "09:00", item(facial, ana)));
        sendJson(patch("/api/v1/services/" + facial), "{'version': 0, 'price': 200}", ADMIN)
                .andExpect(status().isOk());

        // O horário antigo do próprio agendamento não atrapalha.
        sendJson(
                        post(AVAILABILITY),
                        availability(DAY, item(facial, ana)).replace("{'unitId'", "{'appointmentId': '" + id + "', 'unitId'"),
                        ADMIN)
                .andExpect(jsonPath("$[1].startsAt").value(DAY + "T09:15"));
        String path = APPOINTMENTS + "/" + id;
        sendJson(
                        patch(path),
                        "{'version': 0, 'startsAt': '%sT09:30', 'items': [%s, %s]}"
                                .formatted(DAY, item(facial, ana), item(massage, bia)),
                        ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.startsAt").value(DAY + "T09:30"))
                .andExpect(jsonPath("$.totalPrice").value(230.5));
        sendJson(patch(path), "{'version': 0, 'notes': 'x'}", ADMIN)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"));
        long version = version(id);
        sendJson(patch(path), "{'version': %d, 'startsAt': '%sT17:00'}".formatted(version, DAY), ADMIN)
                .andExpect(status().isConflict());
        sendJson(patch(path), "{'version': %d, 'notes': 'Prefere sala fria'}".formatted(version), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes").value("Prefere sala fria"));
        send(get(path), ADMIN)
                .andExpect(jsonPath("$.history.length()").value(2))
                .andExpect(jsonPath("$.history[1].type").value("RESCHEDULED"));
    }

    @Test
    void cancellingFreesTheSlotAndSuggestsTheWaitlist() throws Exception {
        String id = create(APPOINTMENTS, booking(client, "09:00", item(facial, ana)));
        String waiting = createClient("Eva");
        String entry = create(WAITLIST, waitlist(waiting, facial, "MORNING"));
        create(WAITLIST, waitlist(createClient("Fabi"), facial, "AFTERNOON"));
        send(get(WAITLIST + "/matches").param("appointmentId", id), ADMIN).andExpect(status().isConflict());

        changeStatus(id, "CANCELLED", null, ADMIN).andExpect(status().isBadRequest());
        changeStatus(id, "CANCELLED", "Viagem", ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextStatuses.length()").value(0))
                .andExpect(jsonPath("$.editable").value(false));
        changeStatus(id, "CONFIRMED", null, ADMIN).andExpect(status().isConflict());
        send(get(APPOINTMENTS + "/" + id), ADMIN)
                .andExpect(jsonPath("$.history[1].reason").value("Viagem"))
                .andExpect(jsonPath("$.history[1].cancelledBy").value("CLIENT"));
        send(get("/api/v1/audit-logs").param("entityId", id), ADMIN)
                .andExpect(jsonPath("$.items[0].changes.appointmentStatus.after").value("CANCELLED"))
                .andExpect(jsonPath("$.items[0].changes.length()").value(1));

        send(get(WAITLIST + "/matches").param("appointmentId", id), ADMIN)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].entry.client.name").value("Eva"))
                .andExpect(jsonPath("$[0].startsAt").value(DAY + "T09:00"));
        create(
                APPOINTMENTS,
                booking(waiting, "09:00", item(facial, ana))
                        .replace("{'unitId'", "{'waitlistEntryId': '" + entry + "', 'unitId'"));
        send(get(WAITLIST).param("unitId", unit), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void followsTheStatusesOfTheDay() throws Exception {
        String future = create(APPOINTMENTS, booking(client, "09:00", item(massage, ana)));
        changeStatus(future, "IN_PROGRESS", null, ADMIN).andExpect(status().isConflict());
        changeStatus(future, "NO_SHOW", null, ADMIN).andExpect(status().isConflict());
        changeStatus(future, "CONFIRMED", null, ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextStatuses.length()").value(1))
                .andExpect(jsonPath("$.nextStatuses[0]").value("CANCELLED"));

        String arrived = create(APPOINTMENTS, booking(client, TODAY, "00:00", item(massage, bia)));
        changeStatus(arrived, "COMPLETED", null, ADMIN).andExpect(status().isConflict());
        changeStatus(arrived, "IN_PROGRESS", null, ADMIN).andExpect(status().isOk());
        changeStatus(arrived, "CANCELLED", "x", ADMIN).andExpect(status().isConflict());
        sendJson(
                        patch(APPOINTMENTS + "/" + arrived),
                        "{'version': %d, 'startsAt': '%sT09:00'}".formatted(version(arrived), DAY),
                        ADMIN)
                .andExpect(status().isConflict());
        changeStatus(arrived, "COMPLETED", null, ADMIN).andExpect(status().isOk());

        String missed = create(APPOINTMENTS, booking(client, TODAY, "00:00", item(massage, ana))
                .replace("{'unitId'", "{'allowClientOverlap': true, 'unitId'"));
        changeStatus(missed, "NO_SHOW", null, ADMIN).andExpect(status().isOk());
    }

    @Test
    void professionalSeesAndAttendsOnlyTheirOwn() throws Exception {
        String userId = create(
                "/api/v1/users",
                "{'name': 'Gabi', 'email': '%s@teste.local', 'roles': [{'role': 'PROFESSIONAL', 'unitId': '%s'}]}"
                        .formatted(UUID.randomUUID(), unit));
        String gabi = createProfessional("Gabi", userId, massage);
        String mine = create(APPOINTMENTS, booking(client, TODAY, "00:00", item(massage, gabi)));
        String other = create(APPOINTMENTS, booking(createClient("Hugo"), "09:00", item(massage, ana)));

        String own = "appointment:own@" + unit;
        actorId = userId;
        send(get(APPOINTMENTS), own)
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(mine))
                .andExpect(jsonPath("$.items[0].client.phone").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.items[0].nextStatuses.length()").value(1))
                .andExpect(jsonPath("$.items[0].editable").value(false));
        send(get(APPOINTMENTS + "/" + other), own).andExpect(status().isNotFound());
        changeStatus(mine, 0, "CANCELLED", "x", own).andExpect(status().isForbidden());
        changeStatus(mine, 0, "IN_PROGRESS", null, own).andExpect(status().isOk());
        sendJson(post(APPOINTMENTS), booking(client, "10:00", item(massage, gabi)), own)
                .andExpect(status().isForbidden());
        sendJson(post(AVAILABILITY), availability(DAY, item(massage, gabi)), own)
                .andExpect(status().isForbidden());
        send(get(WAITLIST), own).andExpect(status().isForbidden());
        send(get(APPOINTMENTS), "catalog:read").andExpect(status().isForbidden());
    }

    @Test
    void staffReachesOnlyTheirUnit() throws Exception {
        String id = create(APPOINTMENTS, booking(client, "09:00", item(massage, ana)));
        String other = createUnit();
        String[] stranger = {"appointment:read@" + other, "appointment:manage@" + other};
        send(get(APPOINTMENTS + "/" + id), stranger).andExpect(status().isNotFound());
        send(get(APPOINTMENTS), stranger).andExpect(jsonPath("$.totalItems").value(0));
        sendJson(post(APPOINTMENTS), booking(client, "10:00", item(massage, ana)), stranger)
                .andExpect(status().isForbidden());
        String entry = create(WAITLIST, waitlist(client, massage, "ANY"));
        send(delete(WAITLIST + "/" + entry), stranger).andExpect(status().isNotFound());
        send(delete(WAITLIST + "/" + entry), "appointment:manage@" + unit).andExpect(status().isNoContent());
    }

    @Test
    void filtersByDayInTheTimeZoneOfTheUnit() throws Exception {
        create(APPOINTMENTS, booking(client, TODAY, "23:00", item(massage, ana)));
        create(APPOINTMENTS, booking(client, "09:00", item(massage, bia)));
        String day = TODAY.toString();
        send(get(APPOINTMENTS).param("unitId", unit).param("from", day).param("to", day), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1));
        send(get(APPOINTMENTS).param("unitId", unit).param("professionalId", bia), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(1));
        send(get(APPOINTMENTS).param("clientId", client).param("newestFirst", "true"), ADMIN)
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].startsAt").value(DAY + "T09:00"));
    }

    @Test
    void warnsAboutBookingsHitByAgendaChanges() throws Exception {
        create(APPOINTMENTS, booking(client, "09:00", item(facial, ana)));
        sendJson(post("/api/v1/schedule-blocks"), """
                {'unitId': '%s', 'startsAt': '%sT00:00', 'endsAt': '%sT00:00'}"""
                        .formatted(unit, DAY, DAY.plusDays(1)), ADMIN)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.affectedAppointments").value(1));
        setSchedule(ana, unit, 1, "09:30", "12:00").andExpect(jsonPath("$.affectedAppointments").value(1));

        String path = "/api/v1/professionals/" + ana;
        sendJson(patch(path), "{'version': 2, 'active': false}", ADMIN).andExpect(status().isConflict());
        sendJson(patch(path), "{'version': 2, 'unitIds': ['%s']}".formatted(createUnit()), ADMIN)
                .andExpect(status().isConflict());
        sendJson(patch("/api/v1/professionals/" + bia), "{'version': 1, 'active': false}", ADMIN)
                .andExpect(status().isOk());
    }

    @Test
    void calendarShowsWhatOccupiesTheWeek() throws Exception {
        create(APPOINTMENTS, booking(client, "09:00", item(facial, ana), item(massage, bia)));
        String cancelled = create(APPOINTMENTS, booking(createClient("Ivo"), "11:00", item(massage, bia)));
        changeStatus(cancelled, "CANCELLED", "Viagem", ADMIN).andExpect(status().isOk());
        String block = "{'unitId': '%s', 'professionalId': '%s', 'startsAt': '%s', 'endsAt': '%s'}";
        LocalDate next = DAY.plusDays(1);
        create("/api/v1/schedule-blocks", block.formatted(unit, bia, next + "T00:00", next.plusDays(1) + "T00:00"));

        String to = DAY.plusDays(6).toString();
        send(calendar("", DAY.toString(), to), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.professionals.length()").value(2))
                .andExpect(jsonPath("$.professionals[0].workPeriods.length()").value(2))
                .andExpect(jsonPath("$.events.length()").value(2))
                .andExpect(jsonPath("$.events[1].clientName").value("Clara"))
                .andExpect(jsonPath("$.events[1].professionalId").value(bia))
                .andExpect(jsonPath("$.events[1].startsAt").value(DAY + "T10:00"))
                .andExpect(jsonPath("$.blocks.length()").value(1));
        send(calendar("", DAY.toString(), to).param("professionalId", ana), ADMIN)
                .andExpect(jsonPath("$.professionals.length()").value(1))
                .andExpect(jsonPath("$.events.length()").value(1))
                .andExpect(jsonPath("$.blocks.length()").value(0));

        send(calendar("/days", DAY.toString(), to), ADMIN)
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].appointments").value(1))
                .andExpect(jsonPath("$[0].pending").value(1))
                // A folga da Bia só fecha o dia dela.
                .andExpect(jsonPath("$[1].closed").value(false));
        send(calendar("/days", DAY.toString(), to).param("professionalId", bia), ADMIN)
                .andExpect(jsonPath("$[0].appointments").value(1))
                .andExpect(jsonPath("$[0].closed").value(false))
                .andExpect(jsonPath("$[1].closed").value(true));

        send(calendar("", DAY.toString(), DAY.plusDays(7).toString()), ADMIN)
                .andExpect(status().isBadRequest());
        send(calendar("/days", to, DAY.toString()), ADMIN).andExpect(status().isBadRequest());
        send(calendar("", DAY.toString(), to), "appointment:read@" + createUnit())
                .andExpect(status().isNotFound());
    }

    @Test
    void professionalSeesOnlyTheirOwnCalendar() throws Exception {
        String userId = create(
                "/api/v1/users",
                "{'name': 'Gabi', 'email': '%s@teste.local', 'roles': [{'role': 'PROFESSIONAL', 'unitId': '%s'}]}"
                        .formatted(UUID.randomUUID(), unit));
        String gabi = createProfessional("Gabi", userId, massage);
        create(APPOINTMENTS, booking(client, "09:00", item(massage, gabi), item(massage, ana)));
        create(APPOINTMENTS, booking(createClient("Hugo"), "09:00", item(massage, bia)));
        String own = "appointment:own@" + unit;
        send(calendar("", DAY.toString(), DAY.toString()), own).andExpect(status().isForbidden());

        actorId = userId;
        // Pedir a agenda de outra pessoa não muda o que ela recebe.
        send(calendar("", DAY.toString(), DAY.toString()).param("professionalId", bia), own)
                .andExpect(jsonPath("$.professionals.length()").value(1))
                .andExpect(jsonPath("$.professionals[0].id").value(gabi))
                .andExpect(jsonPath("$.events.length()").value(1));
        send(calendar("/days", DAY.toString(), DAY.toString()), own)
                .andExpect(jsonPath("$[0].appointments").value(1));
    }

    @Test
    void professionalSeesOnlyTheirOwnClients() throws Exception {
        String own = "appointment:own@" + unit;
        String userId = create(
                "/api/v1/users",
                "{'name': 'Gabi', 'email': '%s@teste.local', 'roles': [{'role': 'PROFESSIONAL', 'unitId': '%s'}]}"
                        .formatted(UUID.randomUUID(), unit));
        String gabi = createProfessional("Gabi", userId, massage);
        create(APPOINTMENTS, booking(client, "09:00", item(massage, gabi)));
        create(APPOINTMENTS, booking(client, "10:00", item(massage, gabi)));
        create(APPOINTMENTS, booking(createClient("Hugo"), "09:00", item(massage, ana)));
        String cancelled = create(APPOINTMENTS, booking(createClient("Igor"), "11:00", item(massage, gabi)));
        changeStatus(cancelled, 0, "CANCELLED", "x", ADMIN).andExpect(status().isOk());
        String clients = "/api/v1/me/clients";
        send(get("/api/v1/me/professional"), own).andExpect(status().isNotFound());
        send(get(clients), own).andExpect(status().isForbidden());

        actorId = userId;
        send(get("/api/v1/me/professional"), own)
                .andExpect(jsonPath("$.id").value(gabi))
                .andExpect(jsonPath("$.units[0].id").value(unit));
        send(get(clients), own)
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(client))
                .andExpect(jsonPath("$.items[0].phone").doesNotHaveJsonPath());
        send(get(clients).param("search", "clá"), own).andExpect(jsonPath("$.totalItems").value(1));
        send(get(clients).param("search", "Hugo"), own).andExpect(jsonPath("$.totalItems").value(0));
        // Em outra unidade, a permissão não alcança os atendimentos desta.
        send(get(clients), "appointment:own@" + createUnit()).andExpect(jsonPath("$.totalItems").value(0));
        send(get(clients), "client:read").andExpect(status().isForbidden());
    }

    private MockHttpServletRequestBuilder calendar(String path, String from, String to) {
        return get("/api/v1/calendar" + path).param("unitId", unit).param("from", from).param("to", to);
    }

    private int statusOf(String booking) throws Exception {
        return sendJson(post(APPOINTMENTS), booking, ADMIN).andReturn().getResponse().getStatus();
    }

    private static <T> List<T> inParallel(List<Callable<T>> tasks) throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(tasks.size())) {
            List<T> results = new ArrayList<>();
            for (Future<T> future : executor.invokeAll(tasks)) {
                results.add(future.get());
            }
            return results;
        }
    }

    private ResultActions changeStatus(String id, String status, String reason, String... authorities)
            throws Exception {
        return changeStatus(id, version(id), status, reason, authorities);
    }

    private ResultActions changeStatus(String id, long version, String status, String reason, String... authorities)
            throws Exception {
        String why = reason == null ? "" : ", 'reason': '%s', 'cancelledBy': 'CLIENT'".formatted(reason);
        return sendJson(
                put(APPOINTMENTS + "/" + id + "/status"),
                "{'version': %d, 'status': '%s'%s}".formatted(version, status, why),
                authorities);
    }

    private long version(String id) {
        return jdbc.queryForObject("SELECT version FROM appointment WHERE id = ?::uuid", Long.class, id);
    }

    private static String item(String serviceId, String professionalId) {
        String professional = professionalId == null ? "" : ", 'professionalId': '%s'".formatted(professionalId);
        return "{'serviceId': '%s'%s}".formatted(serviceId, professional);
    }

    private String availability(LocalDate date, String... items) {
        return "{'unitId': '%s', 'date': '%s', 'items': [%s]}".formatted(unit, date, String.join(", ", items));
    }

    private String booking(String clientId, String time, String... items) {
        return booking(clientId, DAY, time, items);
    }

    private String booking(String clientId, LocalDate date, String time, String... items) {
        return "{'unitId': '%s', 'clientId': '%s', 'startsAt': '%sT%s', 'items': [%s]}"
                .formatted(unit, clientId, date, time, String.join(", ", items));
    }

    private String waitlist(String clientId, String serviceId, String period) {
        return """
                {'unitId': '%s', 'clientId': '%s', 'serviceId': '%s', 'firstDate': '%s', 'lastDate': '%s',
                 'dayPeriod': '%s'}""".formatted(unit, clientId, serviceId, DAY, DAY, period);
    }

    private String createClient(String name) throws Exception {
        String phone = "119" + (10_000_000 + (int) (Math.random() * 89_999_999));
        return create("/api/v1/clients", "{'name': '%s', 'phone': '%s'}".formatted(name, phone));
    }

    /** Trabalha no dia dos testes das 9h às 12h e hoje o dia todo. */
    private String createProfessional(String name, String userId, String... serviceIds) throws Exception {
        String account = userId == null ? "" : "'userId': '%s', ".formatted(userId);
        String id = create(
                "/api/v1/professionals",
                "{'name': '%s', %s'bond': 'EMPLOYEE', 'unitIds': ['%s'], 'serviceIds': ['%s']}"
                        .formatted(name, account, unit, String.join("', '", serviceIds)));
        setSchedule(id, unit, 0, "09:00", "12:00");
        return id;
    }

    private ResultActions setSchedule(String id, String unitId, long version, String from, String to)
            throws Exception {
        String periods =
                "{'day': '%s', 'startsAt': '%s', 'endsAt': '%s'}".formatted(DAY.getDayOfWeek(), from, to);
        if (unitId.equals(unit)) {
            periods += ", {'day': '%s', 'startsAt': '00:00', 'endsAt': '23:59'}".formatted(TODAY.getDayOfWeek());
        }
        return sendJson(
                        put("/api/v1/professionals/" + id + "/schedule"),
                        "{'version': %d, 'unitId': '%s', 'periods': [%s]}".formatted(version, unitId, periods),
                        ADMIN)
                .andExpect(status().isOk());
    }

    private String createUnit() throws Exception {
        return create(
                "/api/v1/units",
                "{'name': '%s', 'timeZone': 'America/Sao_Paulo'}".formatted(unique("Unidade")));
    }

    private static String unique(String prefix) {
        return prefix + " " + UUID.randomUUID();
    }

    private String create(String path, String json) throws Exception {
        return create(path, json, ADMIN);
    }

    private String create(String path, String json, String[] authorities) throws Exception {
        String response = sendJson(post(path), json, authorities)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String... authorities) throws Exception {
        return mvc.perform(request.with(user(actorId)
                .authorities(Arrays.stream(authorities)
                        .map(SimpleGrantedAuthority::new)
                        .toList())));
    }

    /** Aspas simples deixam o JSON legível dentro do Java. */
    private ResultActions sendJson(MockHttpServletRequestBuilder request, String json, String... authorities)
            throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(json.replace('\'', '"')), authorities);
    }
}
