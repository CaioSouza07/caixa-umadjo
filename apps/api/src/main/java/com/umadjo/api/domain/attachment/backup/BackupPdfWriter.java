package com.umadjo.api.domain.attachment.backup;

import java.awt.Color;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;

import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.MonthSummary;
import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse.PeriodSummary;

public final class BackupPdfWriter {

    private static final Color MUTED = new Color(0x6B, 0x72, 0x80);
    private static final Color SUCCESS = new Color(0x15, 0x80, 0x3D);
    private static final Color DANGER = new Color(0xB9, 0x1C, 0x1C);
    private static final Color LINE = new Color(0xE5, 0xE7, 0xEB);

    private static final Font TITLE = new Font(Font.HELVETICA, 16, Font.BOLD);
    private static final Font SUBTITLE = new Font(Font.HELVETICA, 9, Font.NORMAL, MUTED);
    private static final Font SECTION = new Font(Font.HELVETICA, 12, Font.BOLD);
    private static final Font LABEL = new Font(Font.HELVETICA, 8, Font.NORMAL, MUTED);
    private static final Font TEXT = new Font(Font.HELVETICA, 9, Font.NORMAL);
    private static final Font TEXT_BOLD = new Font(Font.HELVETICA, 9, Font.BOLD);
    private static final Font INDICATOR = new Font(Font.HELVETICA, 12, Font.BOLD);
    private static final Font INDICATOR_IN = new Font(Font.HELVETICA, 12, Font.BOLD, SUCCESS);
    private static final Font INDICATOR_OUT = new Font(Font.HELVETICA, 12, Font.BOLD, DANGER);
    private static final Font BOLD_IN = new Font(Font.HELVETICA, 9, Font.BOLD, SUCCESS);
    private static final Font BOLD_OUT = new Font(Font.HELVETICA, 9, Font.BOLD, DANGER);
    private static final Font SMALL = new Font(Font.HELVETICA, 7, Font.NORMAL, MUTED);

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    private BackupPdfWriter() {
    }

    public static void write(OutputStream out, BackupSnapshot snapshot, LocalDate generatedOn, String backupFileName,
            Function<BackupTransaction, String> receiptLabel) throws IOException {
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        try {
            PdfWriter.getInstance(document, new KeepOpenOutputStream(out));
            document.addTitle(text("Relatório do caixa"));
            document.addCreator("caixa-umadjo");
            document.open();
            header(document, snapshot, generatedOn, backupFileName);
            indicators(document, snapshot.summary().period());
            months(document, snapshot.summary());
            transactions(document, snapshot.transactions(), receiptLabel);
        } catch (DocumentException ex) {
            throw new IOException("Falha ao montar o relatório em PDF", ex);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    private static void header(Document document, BackupSnapshot snapshot, LocalDate generatedOn, String backupFileName) {
        document.add(new Paragraph(text("Relatório do caixa · " + BackupFormat.periodLong(snapshot.firstMonth(), snapshot.untilMonth())), TITLE));
        document.add(new Paragraph(text("Gerado em " + BackupFormat.date(generatedOn) + " · Backup " + backupFileName), SUBTITLE));
    }

    private static void indicators(Document document, PeriodSummary period) {
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setSpacingBefore(12);
        table.addCell(indicator("Saldo inicial", BackupFormat.brl(period.openingBalanceCents()), INDICATOR));
        table.addCell(indicator("Entradas", "+ " + BackupFormat.brl(period.inCents()), INDICATOR_IN));
        table.addCell(indicator("Saídas", "- " + BackupFormat.brl(period.outCents()), INDICATOR_OUT));
        table.addCell(indicator("Saldo final", BackupFormat.brl(period.closingBalanceCents()), INDICATOR));
        document.add(table);
    }

    private static PdfPCell indicator(String label, String value, Font valueFont) {
        PdfPTable inner = new PdfPTable(1);
        inner.addCell(cell(label, LABEL, Element.ALIGN_LEFT, Rectangle.NO_BORDER));
        inner.addCell(cell(value, valueFont, Element.ALIGN_LEFT, Rectangle.NO_BORDER));
        PdfPCell cell = new PdfPCell(inner);
        cell.setBorderColor(LINE);
        cell.setPadding(6);
        return cell;
    }

    private static void months(Document document, TransactionSummaryResponse summary) {
        section(document, "Mês a mês");
        PdfPTable table = table(new float[] { 3, 2, 2, 2, 2 });
        head(table, "Mês", "Entradas", "Saídas", "Resultado", "Saldo no fim");
        for (MonthSummary month : summary.months()) {
            table.addCell(cell(BackupFormat.monthRow(YearMonth.parse(month.month())), TEXT_BOLD, Element.ALIGN_LEFT, Rectangle.BOTTOM));
            table.addCell(cell(BackupFormat.brl(month.inCents()), TEXT, Element.ALIGN_RIGHT, Rectangle.BOTTOM));
            table.addCell(cell(BackupFormat.brl(month.outCents()), TEXT, Element.ALIGN_RIGHT, Rectangle.BOTTOM));
            table.addCell(cell(result(month.resultCents()), resultFont(month.resultCents()), Element.ALIGN_RIGHT, Rectangle.BOTTOM));
            table.addCell(cell(BackupFormat.brl(month.closingBalanceCents()), TEXT_BOLD, Element.ALIGN_RIGHT, Rectangle.BOTTOM));
        }
        document.add(table);
    }

    private static void transactions(Document document, List<BackupTransaction> transactions,
            Function<BackupTransaction, String> receiptLabel) {
        section(document, "Lançamentos do período (" + transactions.size() + ")");
        if (transactions.isEmpty()) {
            document.add(new Paragraph(text("Nenhum lançamento nesse período."), SUBTITLE));
            return;
        }
        PdfPTable table = table(new float[] { 1.8f, 5.2f, 2.4f, 5.6f });
        head(table, "Data", "Descrição", "Valor", "Comprovante");
        long inCents = 0;
        long outCents = 0;
        List<BackupTransaction> sorted = transactions.stream()
                .sorted(Comparator.comparing(BackupTransaction::date)
                        .thenComparing(BackupTransaction::createdAt)
                        .reversed())
                .toList();
        for (BackupTransaction transaction : sorted) {
            long signed = transaction.isIncome() ? transaction.amountCents() : -transaction.amountCents();
            if (transaction.isIncome()) {
                inCents += transaction.amountCents();
            } else {
                outCents += transaction.amountCents();
            }
            table.addCell(cell(BackupFormat.date(transaction.date()), TEXT, Element.ALIGN_LEFT, Rectangle.BOTTOM));
            table.addCell(cell(transaction.description(), TEXT, Element.ALIGN_LEFT, Rectangle.BOTTOM));
            table.addCell(cell(BackupFormat.signedBrl(signed), signed < 0 ? BOLD_OUT : BOLD_IN, Element.ALIGN_RIGHT, Rectangle.BOTTOM));
            table.addCell(cell(receiptLabel.apply(transaction), SMALL, Element.ALIGN_LEFT, Rectangle.BOTTOM));
        }
        total(table, "Total de entradas", "+ " + BackupFormat.brl(inCents), BOLD_IN);
        total(table, "Total de saídas", "- " + BackupFormat.brl(outCents), BOLD_OUT);
        document.add(table);
    }

    private static void total(PdfPTable table, String label, String value, Font font) {
        PdfPCell labelCell = cell(label, LABEL, Element.ALIGN_RIGHT, Rectangle.NO_BORDER);
        labelCell.setColspan(2);
        table.addCell(labelCell);
        table.addCell(cell(value, font, Element.ALIGN_RIGHT, Rectangle.NO_BORDER));
        table.addCell(cell("", TEXT, Element.ALIGN_LEFT, Rectangle.NO_BORDER));
    }

    private static void section(Document document, String title) {
        Paragraph paragraph = new Paragraph(text(title), SECTION);
        paragraph.setSpacingBefore(16);
        paragraph.setSpacingAfter(6);
        document.add(paragraph);
    }

    private static PdfPTable table(float[] widths) {
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        return table;
    }

    private static void head(PdfPTable table, String... labels) {
        for (int index = 0; index < labels.length; index++) {
            int align = index == 0 || labels[index].equals("Descrição") || labels[index].equals("Comprovante")
                    ? Element.ALIGN_LEFT
                    : Element.ALIGN_RIGHT;
            table.addCell(cell(labels[index], LABEL, align, Rectangle.BOTTOM));
        }
    }

    private static PdfPCell cell(String value, Font font, int align, int border) {
        PdfPCell cell = new PdfPCell(new Phrase(text(value), font));
        cell.setHorizontalAlignment(align);
        cell.setBorder(border);
        cell.setBorderColor(LINE);
        cell.setPadding(4);
        return cell;
    }

    private static String result(long cents) {
        return cents == 0 ? BackupFormat.brl(0) : BackupFormat.signedBrl(cents);
    }

    private static Font resultFont(long cents) {
        if (cents > 0) {
            return BOLD_IN;
        }
        return cents < 0 ? BOLD_OUT : TEXT_BOLD;
    }

    static String text(String value) {
        if (value == null) {
            return "";
        }
        CharsetEncoder encoder = WINDOWS_1252.newEncoder();
        StringBuilder safe = new StringBuilder(value.length());
        value.codePoints().forEach(codePoint -> {
            if (Character.isISOControl(codePoint)) {
                safe.append(' ');
            } else if (Character.charCount(codePoint) == 1 && encoder.canEncode((char) codePoint)) {
                safe.append((char) codePoint);
            } else {
                safe.append('?');
            }
        });
        return safe.toString();
    }

    private static final class KeepOpenOutputStream extends FilterOutputStream {

        KeepOpenOutputStream(OutputStream out) {
            super(out);
        }

        @Override
        public void write(byte[] bytes, int offset, int length) throws IOException {
            out.write(bytes, offset, length);
        }

        @Override
        public void close() throws IOException {
            out.flush();
        }
    }
}
