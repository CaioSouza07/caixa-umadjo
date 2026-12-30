package com.umadjo.api.domain.attachment.backup;

import static com.umadjo.api.domain.attachment.backup.BackupFixtures.archived;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.withReceipt;
import static com.umadjo.api.domain.attachment.backup.BackupFixtures.withoutReceipt;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.umadjo.api.domain.transaction.entity.TransactionType;

class BackupEntryNamesTest {

    private static final LocalDate DATE = LocalDate.of(2026, 5, 7);
    private static final String WINDOWS_FORBIDDEN = "<>:\"\\|?*";

    @Test
    @DisplayName("nome: anexos/AAAA-MM/<dd>-<descricao-sem-acento>-<6 primeiros do id>.<ext>")
    void name() {
        UUID id = UUID.fromString("3dbdb30a-769b-4799-b074-aafa12d6086d");
        var transaction = withReceipt(id, DATE, "Oferta do Culto — Jovens, março/2026!", TransactionType.IN, 100,
                "2026/05/a.pdf", "application/pdf", 10);

        assertThat(BackupEntryNames.assign(List.of(transaction)))
                .containsEntry(id, "anexos/2026-05/07-oferta-do-culto-jovens-marco-2026-3dbdb3.pdf");
    }

    @Test
    @DisplayName("extensão pelo tipo: jpg, png e pdf; tipo desconhecido vira .bin")
    void extensions() {
        assertThat(BackupEntryNames.extension("image/jpeg")).isEqualTo("jpg");
        assertThat(BackupEntryNames.extension("image/png")).isEqualTo("png");
        assertThat(BackupEntryNames.extension("application/pdf")).isEqualTo("pdf");
        assertThat(BackupEntryNames.extension("text/plain")).isEqualTo("bin");
    }

    @Test
    @DisplayName("descrição sem nada aproveitável (emoji, símbolos, só acentos combinados) vira 'comprovante'")
    void fallbackSlug() {
        assertThat(BackupEntryNames.slug("🙏🙏 *** ///")).isEqualTo("comprovante");
        assertThat(BackupEntryNames.slug("\u0301\u0303")).isEqualTo("comprovante");
        assertThat(BackupEntryNames.slug("")).isEqualTo("comprovante");
        assertThat(BackupEntryNames.slug(null)).isEqualTo("comprovante");
    }

    @Test
    @DisplayName("slug: limitado a 50 caracteres, sem hífen no fim, sem .., barras nem caracteres proibidos no Windows")
    void slugLimits() {
        String slug = BackupEntryNames.slug("a".repeat(49) + " b c d e f g h");
        assertThat(slug).hasSizeLessThanOrEqualTo(BackupEntryNames.MAX_SLUG_LENGTH).doesNotEndWith("-");
        assertThat(BackupEntryNames.slug("../../etc/passwd: CON <x>|y?*\"z\\")).isEqualTo("etc-passwd-con-x-y-z");
        assertThat(BackupEntryNames.slug("Ação Çedilha ÑANDU Über")).isEqualTo("acao-cedilha-nandu-uber");
    }

    @Test
    @DisplayName("nomes únicos mesmo com data, descrição e 6 primeiros caracteres do id iguais; só anexos não arquivados")
    void uniqueNames() {
        UUID first = UUID.fromString("abcdef00-0000-0000-0000-000000000001");
        UUID second = UUID.fromString("abcdef00-0000-0000-0000-000000000002");
        UUID third = UUID.fromString("abcdef00-0000-0000-0000-000000000003");
        var transactions = List.of(
                withReceipt(first, DATE, "Lanche", TransactionType.OUT, 100, "k1", "image/png", 10),
                withReceipt(second, DATE, "Lanche", TransactionType.OUT, 100, "k2", "image/png", 10),
                withReceipt(third, DATE, "lanche!", TransactionType.OUT, 100, "k3", "image/png", 10),
                withoutReceipt(DATE, "Sem anexo", TransactionType.IN, 100),
                archived(DATE, "Arquivado", 100, "backup-antigo.zip"));

        Map<UUID, String> names = BackupEntryNames.assign(transactions);

        assertThat(names).hasSize(3);
        assertThat(names.get(first)).isEqualTo("anexos/2026-05/07-lanche-abcdef.png");
        assertThat(names.get(second)).isEqualTo("anexos/2026-05/07-lanche-abcdef-2.png");
        assertThat(names.get(third)).isEqualTo("anexos/2026-05/07-lanche-abcdef-3.png");
        assertThat(names.values()).allSatisfy(name -> {
            assertThat(name).hasSizeLessThan(100).doesNotContain("..").startsWith("anexos/");
            assertThat(name.chars().noneMatch(c -> WINDOWS_FORBIDDEN.indexOf(c) >= 0 || c < 32 || c > 126)).isTrue();
        });
    }
}
