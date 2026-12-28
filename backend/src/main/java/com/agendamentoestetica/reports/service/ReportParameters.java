package com.agendamentoestetica.reports.service;

import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Filtros escolhidos. Os que não foram usados são nulos. */
public record ReportParameters(
        UUID unitId, LocalDate from, LocalDate to, UUID clientId, UUID professionalId, UUID serviceId) {

    private static final int MAX_DAYS = 366;

    void requirePeriod() {
        if (from == null || to == null) {
            throw ApiException.invalid("Escolha o período.");
        }
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw ApiException.invalid("Escolha um período de até um ano, com o fim depois do início.");
        }
    }

    ReportParameters withPeriod(LocalDate newFrom, LocalDate newTo) {
        return new ReportParameters(unitId, newFrom, newTo, clientId, professionalId, serviceId);
    }

    /** Nomes usados nas consultas. */
    Map<String, Object> toMap(List<UnitSummary> visible) {
        Map<String, Object> values = new HashMap<>();
        values.put("units", visible.stream().map(UnitSummary::id).toList());
        values.put("from", from);
        values.put("to", to);
        values.put("client", clientId);
        values.put("professional", professionalId);
        values.put("service", serviceId);
        return values;
    }
}
