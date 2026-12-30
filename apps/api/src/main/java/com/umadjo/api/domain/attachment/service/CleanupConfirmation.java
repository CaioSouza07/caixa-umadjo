package com.umadjo.api.domain.attachment.service;

import java.text.Normalizer;
import java.util.Locale;

public final class CleanupConfirmation {

    public static final String FIELD = "confirmation";
    public static final String EXPECTED = "LIMPAR ANEXOS";
    public static final String MISMATCH = "Digite LIMPAR ANEXOS para confirmar.";

    private CleanupConfirmation() {
    }

    public static boolean matches(String value) {
        if (value == null) {
            return false;
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("[\\s\\p{Z}]+", " ")
                .strip()
                .toUpperCase(Locale.ROOT);
        return EXPECTED.equals(normalized);
    }
}
