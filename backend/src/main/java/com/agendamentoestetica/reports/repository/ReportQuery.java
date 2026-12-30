package com.agendamentoestetica.reports.repository;

import com.agendamentoestetica.reports.enums.ReportColumnKind;
import com.agendamentoestetica.reports.enums.ReportFilterKind;
import com.agendamentoestetica.reports.enums.ReportType;
import java.util.List;
import java.util.Set;

/**
 * Definição de um relatório.
 *
 * @param permissions todas são exigidas em cada unidade incluída
 */
public record ReportQuery(
        ReportType type,
        String title,
        String description,
        List<String> permissions,
        Set<ReportFilterKind> filters,
        List<Column> columns) {

    /**
     * @param summed se a coluna aparece na linha de total
     * @param commission se só interessa a quem trabalha com comissão
     */
    public record Column(String label, ReportColumnKind kind, boolean summed, boolean commission) {}
}
