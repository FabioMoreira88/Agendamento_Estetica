package com.agendamentoestetica.reports.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.finance.CashFlowLedger;
import com.agendamentoestetica.organization.CompanySettings;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.reports.dto.ReportDtos;
import com.agendamentoestetica.reports.enums.ReportFilterKind;
import com.agendamentoestetica.reports.enums.ReportFormat;
import com.agendamentoestetica.reports.enums.ReportType;
import com.agendamentoestetica.reports.repository.ReportQueries;
import com.agendamentoestetica.reports.repository.ReportQuery;
import com.agendamentoestetica.reports.repository.ReportRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Relatórios na tela e em arquivo, sempre com as unidades e as permissões de quem pede. */
@Service
public class ReportService {

    private static final int MAX_ROWS = 20_000;
    private static final int MAX_PDF_ROWS = 3_000;
    private static final String CLIENT_LINE = "Cliente: ";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ReportRepository reports;
    private final CashFlowLedger cashFlow;
    private final UnitDirectory units;
    private final ClientDirectory clients;
    private final ProfessionalDirectory professionals;
    private final ServiceCatalog catalog;
    private final AuditTrail audit;
    private final CompanySettings company;

    public ReportService(
            ReportRepository reports,
            CashFlowLedger cashFlow,
            UnitDirectory units,
            ClientDirectory clients,
            ProfessionalDirectory professionals,
            ServiceCatalog catalog,
            AuditTrail audit,
            CompanySettings company) {
        this.reports = reports;
        this.cashFlow = cashFlow;
        this.units = units;
        this.clients = clients;
        this.professionals = professionals;
        this.catalog = catalog;
        this.audit = audit;
        this.company = company;
    }

    /** @param name do arquivo, sem o tipo */
    public record File(String name, byte[] content) {}

    /** Só os que quem pede pode abrir em alguma unidade e que servem para o estabelecimento. */
    public List<ReportDtos.DescriptionResponse> list() {
        boolean commissions = company.hasCommissions();
        return ReportQueries.all().stream()
                .filter(query -> commissions || query.type() != ReportType.COMMISSIONS)
                .filter(query -> units.findAll().stream().anyMatch(unit -> canRead(query, unit)))
                .map(query -> new ReportDtos.DescriptionResponse(
                        query.type(), query.title(), query.description(), List.copyOf(query.filters())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ReportDtos.Response get(ReportType type, ReportParameters parameters, int page, int size) {
        ReportContent report = build(ReportQueries.of(type), parameters);
        int total = report.rows().size();
        int first = (int) Math.min((long) page * size, total);
        return new ReportDtos.Response(
                type,
                report.title(),
                report.columns().stream()
                        .map(column -> new ReportDtos.ColumnResponse(column.label(), column.kind()))
                        .toList(),
                report.rows().subList(first, Math.min(first + size, total)),
                report.totals().isEmpty() ? null : report.totals(),
                page,
                size,
                total,
                (total + size - 1) / size);
    }

    /** A exportação fica na auditoria, porque o arquivo sai do controle do sistema. */
    @Transactional
    public File export(ReportType type, ReportFormat format, ReportParameters parameters) {
        ReportQuery query = ReportQueries.of(type);
        ReportContent report = build(query, parameters);
        if (format == ReportFormat.PDF && report.rows().size() > MAX_PDF_ROWS) {
            throw ApiException.invalid("São linhas demais para um PDF. Reduza o período ou exporte para Excel.");
        }
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("report", report.title());
        values.put("format", format);
        // A auditoria não guarda dados pessoais de clientes, e o nome é um deles.
        values.put(
                "filters",
                report.subtitle().stream()
                        .map(line -> line.startsWith(CLIENT_LINE) ? "Um cliente só" : line)
                        .collect(Collectors.joining("; ")));
        audit.record(new AuditEntry(
                "report.exported", "report", null, parameters.unitId(), AuditChanges.created(values)));
        String name = query.filters().contains(ReportFilterKind.PERIOD)
                ? "%s %s a %s".formatted(report.title(), parameters.from(), parameters.to())
                : report.title();
        return new File(
                name,
                switch (format) {
                    case XLSX -> SpreadsheetWriter.write(report);
                    case PDF -> PdfReportWriter.write(report);
                });
    }

    private ReportContent build(ReportQuery query, ReportParameters parameters) {
        requireFilters(query, parameters);
        List<UnitSummary> visible = units.findAll().stream()
                .filter(unit -> canRead(query, unit)
                        && (parameters.unitId() == null || parameters.unitId().equals(unit.id())))
                .toList();
        if (visible.isEmpty()) {
            // Recusa quem não tem a permissão em lugar nenhum. Os demais pediram uma unidade fora do alcance.
            permissions(query).forEach(CurrentUser::requireScope);
            throw ApiException.notFound("Unidade não encontrada.");
        }
        List<List<Object>> rows = query.type() == ReportType.CASH_FLOW
                ? cashFlowRows(parameters)
                : reports.find(query, parameters.toMap(visible), MAX_ROWS + 1);
        if (rows.size() > MAX_ROWS) {
            throw ApiException.invalid("São linhas demais para um relatório só. Reduza o período ou use mais filtros.");
        }
        ReportContent report = new ReportContent(
                query.title(), describe(query, parameters, visible), query.columns(), rows, sum(query, rows));
        return query.type() == ReportType.COMMISSIONS || company.hasCommissions()
                ? report
                : withoutEmptyCommissions(report);
    }

    /** Se houve comissão no período, a coluna continua, porque sem ela o resultado não fecharia. */
    private static ReportContent withoutEmptyCommissions(ReportContent report) {
        List<ReportQuery.Column> columns = report.columns();
        List<Integer> kept = IntStream.range(0, columns.size())
                .filter(index -> !columns.get(index).commission()
                        || !report.totals().isEmpty()
                                && report.totals().get(index).signum() != 0)
                .boxed()
                .toList();
        return new ReportContent(
                report.title(),
                report.subtitle(),
                pick(columns, kept),
                report.rows().stream().map(row -> pick(row, kept)).toList(),
                report.totals().isEmpty() ? List.of() : pick(report.totals(), kept));
    }

    /** Aceita valores nulos, que são células vazias. */
    private static <T> List<T> pick(List<T> values, List<Integer> indexes) {
        return indexes.stream().map(values::get).collect(Collectors.toList());
    }

    private static void requireFilters(ReportQuery query, ReportParameters parameters) {
        Set<ReportFilterKind> accepted = query.filters();
        if (accepted.contains(ReportFilterKind.PERIOD)) {
            parameters.requirePeriod();
        }
        // Ignorar o filtro mostraria mais do que a pessoa pensa que está vendo.
        if (!accepted.contains(ReportFilterKind.CLIENT) && parameters.clientId() != null
                || !accepted.contains(ReportFilterKind.PROFESSIONAL) && parameters.professionalId() != null
                || !accepted.contains(ReportFilterKind.SERVICE) && parameters.serviceId() != null) {
            throw ApiException.invalid("Este relatório não aceita um dos filtros.");
        }
    }

    /** Ver relatórios não dá acesso a dados que a pessoa não vê nas outras telas. */
    private static Stream<String> permissions(ReportQuery query) {
        return Stream.concat(Stream.of("report:read"), query.permissions().stream());
    }

    private static boolean canRead(ReportQuery query, UnitSummary unit) {
        return permissions(query)
                .allMatch(permission -> CurrentUser.scopeOf(permission).includes(unit.id()));
    }

    private List<List<Object>> cashFlowRows(ReportParameters parameters) {
        return cashFlow.findDays(parameters.unitId(), parameters.from(), parameters.to()).stream()
                .map(day -> List.<Object>of(
                        day.day(), day.received(), day.paid(), day.expectedIn(), day.expectedOut(), day.balance()))
                .toList();
    }

    private static List<BigDecimal> sum(ReportQuery query, List<List<Object>> rows) {
        if (rows.isEmpty() || query.columns().stream().noneMatch(ReportQuery.Column::summed)) {
            return List.of();
        }
        List<BigDecimal> totals = new ArrayList<>();
        for (int column = 0; column < query.columns().size(); column++) {
            BigDecimal total = null;
            if (query.columns().get(column).summed()) {
                total = BigDecimal.ZERO;
                for (List<Object> row : rows) {
                    if (row.get(column) instanceof BigDecimal value) {
                        total = total.add(value);
                    }
                }
            }
            totals.add(total);
        }
        return totals;
    }

    private List<String> describe(ReportQuery query, ReportParameters parameters, List<UnitSummary> visible) {
        List<String> lines = new ArrayList<>();
        lines.add(visible.size() == 1
                ? "Unidade: " + visible.getFirst().name()
                : "Unidades: " + visible.stream().map(UnitSummary::name).collect(Collectors.joining(", ")));
        if (query.filters().contains(ReportFilterKind.PERIOD)) {
            lines.add("Período: %s a %s".formatted(DAY.format(parameters.from()), DAY.format(parameters.to())));
        } else {
            lines.add("Situação em " + DAY.format(LocalDate.now(ZoneId.of(visible.getFirst().timeZone()))));
        }
        if (parameters.clientId() != null) {
            lines.add(CLIENT_LINE
                    + clients.findByIds(List.of(parameters.clientId())).stream()
                            .map(ClientSummary::name)
                            .findFirst()
                            .orElseThrow(() -> ApiException.notFound("Cliente não encontrado.")));
        }
        if (parameters.professionalId() != null) {
            String name = professionals
                    .findNames(Set.of(parameters.professionalId()))
                    .get(parameters.professionalId());
            if (name == null) {
                throw ApiException.notFound("Profissional não encontrado.");
            }
            lines.add("Profissional: " + name);
        }
        if (parameters.serviceId() != null) {
            lines.add("Serviço: "
                    + catalog.findByIds(List.of(parameters.serviceId())).stream()
                            .map(ServiceSummary::name)
                            .findFirst()
                            .orElseThrow(() -> ApiException.notFound("Serviço não encontrado.")));
        }
        return lines;
    }
}
