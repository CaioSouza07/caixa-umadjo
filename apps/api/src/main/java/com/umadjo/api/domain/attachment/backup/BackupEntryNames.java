package com.umadjo.api.domain.attachment.backup;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.umadjo.api.domain.attachment.service.AttachmentFileType;

public final class BackupEntryNames {

    public static final String REPORT = "relatorio.pdf";
    public static final String CSV = "lancamentos.csv";
    static final String ATTACHMENTS_DIR = "anexos/";
    static final int MAX_SLUG_LENGTH = 50;
    static final String FALLBACK_SLUG = "comprovante";

    private BackupEntryNames() {
    }

    public static Map<UUID, String> assign(List<BackupTransaction> transactions) {
        Map<UUID, String> names = new LinkedHashMap<>();
        Set<String> used = new HashSet<>(Set.of(REPORT, CSV));
        for (BackupTransaction transaction : transactions) {
            if (!transaction.hasStoredReceipt()) {
                continue;
            }
            BackupReceipt receipt = transaction.receipt();
            String base = "%s%04d-%02d/%02d-%s-%s".formatted(ATTACHMENTS_DIR, transaction.date().getYear(),
                    transaction.date().getMonthValue(), transaction.date().getDayOfMonth(), slug(transaction.description()),
                    receipt.attachmentId().toString().substring(0, 6));
            String extension = "." + extension(receipt.contentType());
            String name = base + extension;
            for (int suffix = 2; !used.add(name); suffix++) {
                name = base + "-" + suffix + extension;
            }
            names.put(receipt.attachmentId(), name);
        }
        return names;
    }

    static String slug(String description) {
        String plain = Normalizer.normalize(description == null ? "" : description, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
        StringBuilder slug = new StringBuilder();
        boolean pendingDash = false;
        for (int index = 0; index < plain.length() && slug.length() < MAX_SLUG_LENGTH; index++) {
            char c = plain.charAt(index);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                if (pendingDash && !slug.isEmpty()) {
                    slug.append('-');
                }
                pendingDash = false;
                slug.append(c);
            } else {
                pendingDash = true;
            }
        }
        String result = slug.length() > MAX_SLUG_LENGTH ? slug.substring(0, MAX_SLUG_LENGTH) : slug.toString();
        while (result.endsWith("-")) {
            result = result.substring(0, result.length() - 1);
        }
        return result.isEmpty() ? FALLBACK_SLUG : result;
    }

    static String extension(String contentType) {
        return Arrays.stream(AttachmentFileType.values())
                .filter(type -> type.contentType().equals(contentType))
                .map(AttachmentFileType::extension)
                .findFirst()
                .orElse("bin");
    }
}
