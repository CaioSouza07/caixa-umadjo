package com.umadjo.api.domain.attachment.backup;

import static com.umadjo.api.domain.attachment.backup.BackupFixtures.archived;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.withReceipt;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.withoutReceipt;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.umadjo.api.domain.transaction.entity.TransactionType;

class BackupCsvWriterTest {

    private static final LocalDate DATE = LocalDate.of(2026, 4, 9);

    private static String csv(List<BackupTransaction> transactions) throws Exception {
        var out = new ByteArrayOutputStream();
        var labels = new BackupReceiptLabels(BackupEntryNames.assign(transactions));
        BackupCsvWriter.write(out, transactions, labels::of);
        byte[] bytes = out.toByteArray();
        assertThat(Arrays.copyOf(bytes, 3)).containsExactly(0xEF, 0xBB, 0xBF);
        return new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("UTF-8 com BOM, separador ;, cabeçalho, CRLF, valor positivo 1234,56, tipo e acentos preservados")
    void format() throws Exception {
        UUID id = UUID.fromString("aaaaaa11-0000-0000-0000-000000000000");
        String content = csv(List.of(
                withReceipt(id, DATE, "Doação da irmã Conceição", TransactionType.IN, 123456, "k", "image/jpeg", 10),
                withoutReceipt(DATE, "Gás", TransactionType.OUT, 5),
                withoutReceipt(DATE, "Cantina — Festa", TransactionType.CANTINA, 9900)));

        assertThat(content).isEqualTo("data;descricao;tipo;valor;comprovante\r\n"
                + "09/04/2026;Doação da irmã Conceição;Entrada;1234,56;anexos/2026-04/09-doacao-da-irma-conceicao-aaaaaa.jpg\r\n"
                + "09/04/2026;Gás;Saída;0,05;\r\n"
                + "09/04/2026;Cantina — Festa;Entrada;99,00;\r\n");
    }

    @Test
    @DisplayName("escape de ;, aspas e quebras de linha")
    void escaping() throws Exception {
        String content = csv(List.of(withoutReceipt(DATE, "Lanche; refri \"gelado\"\nsegunda linha", TransactionType.OUT, 100)));

        assertThat(content).contains("09/04/2026;\"Lanche; refri \"\"gelado\"\"\nsegunda linha\";Saída;1,00;\r\n");
    }

    @Test
    @DisplayName("descrição que começa com =, +, - ou @ é neutralizada com apóstrofo para o Excel não executar fórmula")
    void formulaInjection() throws Exception {
        String content = csv(List.of(
                withoutReceipt(DATE, "=HYPERLINK(\"http://x\";\"y\")", TransactionType.OUT, 100),
                withoutReceipt(DATE, "+55 telefone", TransactionType.OUT, 100),
                withoutReceipt(DATE, "-10 desconto", TransactionType.OUT, 100),
                withoutReceipt(DATE, "@soma", TransactionType.OUT, 100)));

        assertThat(content).contains(";\"'=HYPERLINK(\"\"http://x\"\";\"\"y\"\")\";")
                .contains(";'+55 telefone;")
                .contains(";'-10 desconto;")
                .contains(";'@soma;");
    }

    @Test
    @DisplayName("comprovante já arquivado em limpeza anterior: 'Arquivado em <nome do ZIP>'")
    void archivedReceipt() throws Exception {
        String content = csv(List.of(archived(DATE, "Conta de luz", 100, "backup-caixa-umadjo-anexos-ate-2026-01.zip")));

        assertThat(content).contains("09/04/2026;Conta de luz;Saída;1,00;Arquivado em backup-caixa-umadjo-anexos-ate-2026-01.zip\r\n");
    }
}
