package com.umadjo.api.domain.attachment.backup;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import com.umadjo.api.domain.transaction.dto.TransactionSummaryResponse;
import com.umadjo.api.domain.transaction.entity.TransactionType;
import com.umadjo.api.domain.transaction.repository.MonthlyTotals;
import com.umadjo.api.domain.transaction.service.MonthRange;
import com.umadjo.api.domain.transaction.service.TransactionSummaryCalculator;

public final class BackupFixtures {

    public static final LocalDate GENERATED_ON = LocalDate.of(2026, 12, 30);

    private BackupFixtures() {
    }

    public static byte[] pdfContent(String marker, int size) {
        byte[] header = ("%PDF-1.7 " + marker + " ").getBytes(StandardCharsets.UTF_8);
        byte[] content = Arrays.copyOf(header, Math.max(size, header.length));
        Arrays.fill(content, header.length, content.length, (byte) 'x');
        return content;
    }

    public static BackupTransaction withReceipt(UUID attachmentId, LocalDate date, String description, TransactionType type,
            long amountCents, String storageKey, String contentType, long sizeBytes) {
        return new BackupTransaction(UUID.randomUUID(), date, description, type, amountCents,
                date.atStartOfDay().toInstant(ZoneOffset.UTC),
                new BackupReceipt(attachmentId, storageKey, contentType, sizeBytes, null));
    }

    public static BackupTransaction archived(LocalDate date, String description, long amountCents, String archivedIn) {
        return new BackupTransaction(UUID.randomUUID(), date, description, TransactionType.OUT, amountCents,
                date.atStartOfDay().toInstant(ZoneOffset.UTC),
                new BackupReceipt(UUID.randomUUID(), null, "application/pdf", 10, archivedIn));
    }

    public static BackupTransaction withoutReceipt(LocalDate date, String description, TransactionType type, long amountCents) {
        return new BackupTransaction(UUID.randomUUID(), date, description, type, amountCents,
                date.atStartOfDay().toInstant(ZoneOffset.UTC), null);
    }

    public static BackupSnapshot snapshot(YearMonth first, YearMonth until, long openingCents, List<BackupTransaction> transactions) {
        List<MonthlyTotals> monthly = new ArrayList<>();
        for (YearMonth month = first; !month.isAfter(until); month = month.plusMonths(1)) {
            YearMonth current = month;
            List<BackupTransaction> inMonth = transactions.stream().filter(t -> YearMonth.from(t.date()).equals(current)).toList();
            if (inMonth.isEmpty()) {
                continue;
            }
            long in = inMonth.stream().filter(BackupTransaction::isIncome).mapToLong(BackupTransaction::amountCents).sum();
            long out = inMonth.stream().filter(t -> !t.isIncome()).mapToLong(BackupTransaction::amountCents).sum();
            monthly.add(totals(current, in, out, inMonth.size()));
        }
        TransactionSummaryResponse summary = TransactionSummaryCalculator.calculate(new MonthRange(first, until), openingCents,
                openingCents, monthly, List.of());
        return new BackupSnapshot(first, until, transactions, summary);
    }

    private static MonthlyTotals totals(YearMonth month, long in, long out, long count) {
        return new MonthlyTotals() {
            @Override
            public int getYear() {
                return month.getYear();
            }

            @Override
            public int getMonth() {
                return month.getMonthValue();
            }

            @Override
            public long getInCents() {
                return in;
            }

            @Override
            public long getOutCents() {
                return out;
            }

            @Override
            public long getCantinaCents() {
                return 0;
            }

            @Override
            public long getCount() {
                return count;
            }
        };
    }
}
