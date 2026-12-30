package com.umadjo.api.domain.attachment.backup;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;

import com.umadjo.api.domain.transaction.entity.TransactionType;

public final class BackupCsvWriter {

    static final String HEADER = "data;descricao;tipo;valor;comprovante";
    static final String LINE_BREAK = "\r\n";
    private static final String FORMULA_PREFIXES = "=+-@\t\r";

    private BackupCsvWriter() {
    }

    public static void write(OutputStream out, List<BackupTransaction> transactions,
            Function<BackupTransaction, String> receiptLabel) throws IOException {
        Writer writer = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
        writer.write('\uFEFF');
        writer.write(HEADER);
        writer.write(LINE_BREAK);
        for (BackupTransaction transaction : transactions) {
            writer.write(String.join(";",
                    BackupFormat.date(transaction.date()),
                    field(neutralizeFormula(transaction.description())),
                    type(transaction.type()),
                    BackupFormat.decimal(transaction.amountCents()),
                    field(neutralizeFormula(receiptLabel.apply(transaction)))));
            writer.write(LINE_BREAK);
        }
        writer.flush();
    }

    static String type(TransactionType type) {
        return type == TransactionType.OUT ? "Saída" : "Entrada";
    }

    static String neutralizeFormula(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return FORMULA_PREFIXES.indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
    }

    static String field(String value) {
        if (value.indexOf(';') < 0 && value.indexOf('"') < 0 && value.indexOf('\n') < 0 && value.indexOf('\r') < 0) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
