package com.agendamentoestetica.reports.dto;

import com.agendamentoestetica.reports.enums.ReportColumnKind;
import com.agendamentoestetica.reports.enums.ReportFilterKind;
import com.agendamentoestetica.reports.enums.ReportType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

public final class ReportDtos {

    private ReportDtos() {}

    @Schema(name = "ReportDescription")
    public record DescriptionResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ReportType type,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String title,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String description,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Os que ele aceita, além da unidade, que vale em todos")
                    List<ReportFilterKind> filters) {}

    @Schema(name = "ReportColumn")
    public record ColumnResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String label,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ReportColumnKind kind) {}

    @Schema(name = "Report")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ReportType type,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String title,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ColumnResponse> columns,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Um valor por coluna: texto, número, data, data e hora sem fuso ou nulo")
                    List<List<Object>> rows,
            @Schema(description = "Soma de todas as páginas, com nulo nas colunas sem soma. Ausente se não há somas")
                    List<BigDecimal> totals,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int page,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int size,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long totalItems,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int totalPages) {}
}
