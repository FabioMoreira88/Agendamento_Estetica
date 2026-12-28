package com.agendamentoestetica.reports.service;

import com.agendamentoestetica.reports.repository.ReportQuery;
import java.math.BigDecimal;
import java.util.List;

/**
 * Relatório pronto para mostrar ou exportar.
 *
 * @param subtitle unidade, período e filtros, para quem lê o arquivo fora do sistema
 * @param totals um valor por coluna, nulo nas que não somam. Vazia quando nenhuma soma
 */
record ReportContent(
        String title,
        List<String> subtitle,
        List<ReportQuery.Column> columns,
        List<List<Object>> rows,
        List<BigDecimal> totals) {}
