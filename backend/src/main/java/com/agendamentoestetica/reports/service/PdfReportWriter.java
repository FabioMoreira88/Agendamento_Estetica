package com.agendamentoestetica.reports.service;

import com.agendamentoestetica.reports.enums.ReportColumnKind;
import com.agendamentoestetica.reports.repository.ReportQuery;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.HeaderFooter;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;

/** Uma tabela em folhas A4 deitadas, com o cabeçalho repetido e as páginas numeradas. */
final class PdfReportWriter {

    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
    private static final Font TEXT = FontFactory.getFont(FontFactory.HELVETICA, 8);
    private static final Font STRONG = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
    private static final Color HEADER = new Color(0xED, 0xE7, 0xF0);
    private static final Color LINE = new Color(0xCC, 0xCC, 0xCC);

    private PdfReportWriter() {}

    static byte[] write(ReportContent report) {
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        try (Document document = new Document(PageSize.A4.rotate(), 28, 28, 28, 36)) {
            org.openpdf.text.pdf.PdfWriter.getInstance(document, file);
            document.addTitle(report.title());
            HeaderFooter footer = new HeaderFooter(new Phrase(report.title() + ", página ", TEXT), true);
            footer.setBorder(Rectangle.NO_BORDER);
            footer.setAlignment(Element.ALIGN_RIGHT);
            document.setFooter(footer);
            document.open();
            document.add(new Paragraph(report.title(), TITLE));
            for (String line : report.subtitle()) {
                document.add(new Paragraph(line, TEXT));
            }
            document.add(toTable(report));
        }
        return file.toByteArray();
    }

    private static PdfPTable toTable(ReportContent report) {
        PdfPTable table = new PdfPTable(report.columns().size());
        float[] widths = new float[report.columns().size()];
        for (int column = 0; column < widths.length; column++) {
            widths[column] = width(report.columns().get(column).kind());
        }
        table.setWidths(widths);
        table.setWidthPercentage(100);
        table.setSpacingBefore(10);
        table.setHeaderRows(1);
        for (ReportQuery.Column column : report.columns()) {
            PdfPCell cell = cell(column.label(), STRONG, column.kind());
            cell.setBackgroundColor(HEADER);
            table.addCell(cell);
        }
        for (List<Object> values : report.rows()) {
            for (int column = 0; column < widths.length; column++) {
                ReportColumnKind kind = report.columns().get(column).kind();
                table.addCell(cell(ReportText.format(values.get(column), kind), TEXT, kind));
            }
        }
        if (!report.totals().isEmpty()) {
            for (int column = 0; column < widths.length; column++) {
                ReportColumnKind kind = report.columns().get(column).kind();
                String total = ReportText.format(report.totals().get(column), kind);
                PdfPCell cell = cell(column == 0 && total.isEmpty() ? "Total" : total, STRONG, kind);
                cell.setBackgroundColor(HEADER);
                table.addCell(cell);
            }
        }
        return table;
    }

    private static PdfPCell cell(String text, Font font, ReportColumnKind kind) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(LINE);
        cell.setPadding(4);
        cell.setHorizontalAlignment(kind.isNumber() ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        return cell;
    }

    private static float width(ReportColumnKind kind) {
        return switch (kind) {
            case TEXT -> 2.2f;
            case DATE_TIME -> 1.7f;
            case DATE, MONEY -> 1.3f;
            case QUANTITY, PERCENT -> 1.1f;
        };
    }
}
