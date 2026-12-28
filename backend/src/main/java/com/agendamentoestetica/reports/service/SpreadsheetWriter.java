package com.agendamentoestetica.reports.service;

import com.agendamentoestetica.reports.enums.ReportColumnKind;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;

/** Os números e as datas vão como valores do Excel, e não como texto, para que dê para somar e filtrar. */
final class SpreadsheetWriter {

    private static final int MAX_SHEET_NAME = 31;

    private SpreadsheetWriter() {}

    static byte[] write(ReportContent report) {
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        try (Workbook workbook = new Workbook(file, "Agendamento Estética", "1.0")) {
            Worksheet sheet = workbook.newWorksheet(
                    report.title().substring(0, Math.min(MAX_SHEET_NAME, report.title().length())));
            int row = 0;
            sheet.value(row, 0, report.title());
            sheet.style(row, 0).bold().fontSize(14).set();
            for (String line : report.subtitle()) {
                sheet.value(++row, 0, line);
            }
            row += 2;
            int header = row;
            int last = report.columns().size() - 1;
            for (int column = 0; column <= last; column++) {
                sheet.value(header, column, report.columns().get(column).label());
                sheet.width(column, width(report.columns().get(column).kind()));
            }
            sheet.range(header, 0, header, last).style().bold().fillColor("EDE7F0").set();
            sheet.freezePane(0, header + 1);
            for (List<Object> values : report.rows()) {
                row++;
                for (int column = 0; column <= last; column++) {
                    write(sheet, row, column, values.get(column), report.columns().get(column).kind());
                }
            }
            if (!report.rows().isEmpty()) {
                sheet.setAutoFilter(header, 0, row, last);
            }
            if (!report.totals().isEmpty()) {
                row++;
                sheet.value(row, 0, "Total");
                for (int column = 0; column <= last; column++) {
                    if (report.totals().get(column) != null) {
                        write(sheet, row, column, report.totals().get(column), report.columns().get(column).kind());
                    }
                }
                sheet.range(row, 0, row, last).style().bold().set();
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return repack(file.toByteArray());
    }

    /**
     * A biblioteca grava o zip de um jeito que o Excel lê e o LibreOffice recusa. Gravar de novo com o Java resolve nos
     * dois. O arquivo temporário existe porque só {@link ZipFile} consegue ler o original.
     */
    private static byte[] repack(byte[] original) {
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        try {
            Path temporary = Files.createTempFile("relatorio", ".xlsx");
            try {
                Files.write(temporary, original);
                try (ZipFile source = new ZipFile(temporary.toFile());
                        ZipOutputStream target = new ZipOutputStream(file)) {
                    for (ZipEntry entry : Collections.list(source.entries())) {
                        target.putNextEntry(new ZipEntry(entry.getName()));
                        source.getInputStream(entry).transferTo(target);
                    }
                }
            } finally {
                Files.delete(temporary);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return file.toByteArray();
    }

    private static void write(Worksheet sheet, int row, int column, Object value, ReportColumnKind kind) {
        switch (value) {
            case null -> {
                return;
            }
            case BigDecimal number when kind == ReportColumnKind.PERCENT ->
                sheet.value(row, column, number.movePointLeft(2));
            case BigDecimal number -> sheet.value(row, column, number);
            case LocalDate day -> sheet.value(row, column, day);
            case LocalDateTime instant -> sheet.value(row, column, instant);
            default -> sheet.value(row, column, value.toString());
        }
        String format =
                switch (kind) {
                    case TEXT -> null;
                    case DATE -> "dd/mm/yyyy";
                    case DATE_TIME -> "dd/mm/yyyy hh:mm";
                    case MONEY -> "#,##0.00";
                    case QUANTITY ->
                        // Com casas opcionais, o Excel mostraria 198 como "198,".
                        value instanceof BigDecimal number
                                        && number.stripTrailingZeros().scale() > 0
                                ? "#,##0.###"
                                : "#,##0";
                    case PERCENT -> "0.0%";
                };
        if (format != null) {
            sheet.style(row, column).format(format).set();
        }
    }

    private static int width(ReportColumnKind kind) {
        return switch (kind) {
            case TEXT -> 28;
            case DATE_TIME -> 17;
            case DATE, MONEY -> 14;
            case QUANTITY, PERCENT -> 12;
        };
    }
}
