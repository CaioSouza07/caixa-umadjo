package com.umadjo.api.domain.attachment.backup;

import static com.umadjo.api.domain.attachment.backup.BackupFixtures.GENERATED_ON;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.archived;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.snapshot;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.withReceipt;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.withoutReceipt;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

import com.umadjo.api.domain.transaction.entity.TransactionType;

class BackupPdfWriterTest {

    private static String extract(byte[] pdf) throws Exception {
        PdfReader reader = new PdfReader(pdf);
        try {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder text = new StringBuilder();
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                text.append(extractor.getTextFromPage(page)).append('\n');
            }
            return text.toString();
        } finally {
            reader.close();
        }
    }

    private static byte[] write(BackupSnapshot snapshot) throws Exception {
        var out = new ByteArrayOutputStream();
        var labels = new BackupReceiptLabels(BackupEntryNames.assign(snapshot.transactions()));
        BackupPdfWriter.write(out, snapshot, GENERATED_ON, "backup-caixa-umadjo-anexos-ate-2026-05.zip", labels::of);
        return out.toByteArray();
    }

    @Test
    @DisplayName("PDF não vazio com título, indicadores, mês a mês, lançamentos, acentos e o nome do comprovante")
    void content() throws Exception {
        UUID id = UUID.fromString("bbbbbb22-0000-0000-0000-000000000000");
        var snapshot = snapshot(YearMonth.of(2026, 4), YearMonth.of(2026, 5), 10000, List.of(
                withReceipt(id, LocalDate.of(2026, 4, 3), "Oferta da reunião de março", TransactionType.IN, 123456, "k",
                        "application/pdf", 10),
                withoutReceipt(LocalDate.of(2026, 5, 20), "Pão de queijo e café", TransactionType.OUT, 2550),
                archived(LocalDate.of(2026, 5, 21), "Conta de luz", 9000, "backup-antigo.zip")));

        byte[] pdf = write(snapshot);

        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        String text = extract(pdf);
        assertThat(text)
                .contains("Relatório do caixa · abril de 2026 a maio de 2026")
                .contains("Gerado em 30/12/2026")
                .contains("Saldo inicial").contains("R$ 100,00")
                .contains("Entradas").contains("+ R$ 1.234,56")
                .contains("Saídas").contains("- R$ 115,50")
                .contains("Saldo final").contains("R$ 1.219,06")
                .contains("Mês a mês").contains("Abril 2026").contains("Maio 2026")
                .contains("Lançamentos do período (3)")
                .contains("Oferta da reunião de março")
                .contains("Pão de queijo e café")
                .contains("Arquivado em backup-antigo.zip")
                .contains("Total de entradas").contains("Total de saídas");
        assertThat(text.replace("\n", "")).contains("anexos/2026-04/03-oferta-da-reuniao-de-marco-bbbbbb.pdf");
    }

    @Test
    @DisplayName("caractere fora da fonte (emoji) não derruba o PDF: vira '?'")
    void emoji() throws Exception {
        var snapshot = snapshot(YearMonth.of(2026, 5), YearMonth.of(2026, 5), 0, List.of(
                withoutReceipt(LocalDate.of(2026, 5, 2), "Bolo 🎂 da Ação 中文", TransactionType.IN, 100)));

        String text = extract(write(snapshot));

        assertThat(text).contains("Bolo ? da Ação ??");
        assertThat(BackupPdfWriter.text("a\tb🙂€")).isEqualTo("a b?€");
    }

    @Test
    @DisplayName("não fecha o stream recebido (ele é a entrada do ZIP)")
    void keepsStreamOpen() throws Exception {
        var closed = new boolean[] { false };
        OutputStream out = new ByteArrayOutputStream() {
            @Override
            public void close() {
                closed[0] = true;
            }
        };
        var snapshot = snapshot(YearMonth.of(2026, 5), YearMonth.of(2026, 5), 0,
                List.of(withoutReceipt(LocalDate.of(2026, 5, 2), "Oferta", TransactionType.IN, 100)));

        BackupPdfWriter.write(out, snapshot, GENERATED_ON, "b.zip", t -> "");

        assertThat(closed[0]).isFalse();
    }
}
