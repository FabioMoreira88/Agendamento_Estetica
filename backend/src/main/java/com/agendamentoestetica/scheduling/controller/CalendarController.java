package com.agendamentoestetica.scheduling.controller;

import com.agendamentoestetica.scheduling.dto.CalendarDtos;
import com.agendamentoestetica.scheduling.service.CalendarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade e do profissional, então são conferidas em {@link CalendarService}. */
@RestController
@RequestMapping("/api/v1/calendar")
@Tag(name = "Agenda")
public class CalendarController {

    private final CalendarService calendar;

    public CalendarController(CalendarService calendar) {
        this.calendar = calendar;
    }

    @GetMapping
    @Operation(
            operationId = "getCalendar",
            summary = "Ver atendimentos, horários de trabalho e bloqueios de até 7 dias")
    public CalendarDtos.Response get(
            @RequestParam UUID unitId,
            @RequestParam(required = false) UUID professionalId,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to) {
        return calendar.get(unitId, professionalId, from, to);
    }

    @GetMapping("/days")
    @Operation(operationId = "listCalendarDays", summary = "Contar os agendamentos de cada dia, em até 42 dias")
    public List<CalendarDtos.Day> summarize(
            @RequestParam UUID unitId,
            @RequestParam(required = false) UUID professionalId,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to) {
        return calendar.summarize(unitId, professionalId, from, to);
    }
}
