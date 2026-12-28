package com.agendamentoestetica.reports.controller;

import com.agendamentoestetica.reports.dto.ReportDtos;
import com.agendamentoestetica.reports.enums.ReportFormat;
import com.agendamentoestetica.reports.enums.ReportType;
import com.agendamentoestetica.reports.service.ReportParameters;
import com.agendamentoestetica.reports.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem do relatório e da unidade, então são conferidas no serviço. */
@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Relatórios")
public class ReportController {

    private static final MediaType SPREADSHEET =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping
    @Operation(operationId = "listReports", summary = "Listar os relatórios que a pessoa pode abrir")
    public List<ReportDtos.DescriptionResponse> list() {
        return reports.list();
    }

    @GetMapping("/{type}")
    @Operation(
            operationId = "getReport",
            summary = "Ver um relatório",
            description = "O período é obrigatório nos que o aceitam. Um filtro que o relatório não aceita é recusado")
    public ReportDtos.Response get(
            @PathVariable ReportType type,
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) UUID clientId,
            @RequestParam(required = false) UUID professionalId,
            @RequestParam(required = false) UUID serviceId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int size) {
        return reports.get(
                type, new ReportParameters(unitId, from, to, clientId, professionalId, serviceId), page, size);
    }

    @GetMapping(
            path = "/{type}/file",
            produces = {
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                MediaType.APPLICATION_PDF_VALUE
            })
    @Operation(operationId = "exportReport", summary = "Baixar um relatório inteiro em Excel ou PDF")
    public ResponseEntity<Resource> export(
            @PathVariable ReportType type,
            @RequestParam ReportFormat format,
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) UUID clientId,
            @RequestParam(required = false) UUID professionalId,
            @RequestParam(required = false) UUID serviceId) {
        ReportService.File file = reports.export(
                type, format, new ReportParameters(unitId, from, to, clientId, professionalId, serviceId));
        String name = file.name() + (format == ReportFormat.PDF ? ".pdf" : ".xlsx");
        return ResponseEntity.ok()
                .contentType(format == ReportFormat.PDF ? MediaType.APPLICATION_PDF : SPREADSHEET)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(name, StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(new ByteArrayResource(file.content()));
    }
}
