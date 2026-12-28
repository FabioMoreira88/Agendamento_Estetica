package com.agendamentoestetica.reports.service;

import java.time.LocalDate;
import java.util.UUID;

/** Filtros escolhidos. Os que não foram usados são nulos. */
public record ReportParameters(
        UUID unitId, LocalDate from, LocalDate to, UUID clientId, UUID professionalId, UUID serviceId) {}
