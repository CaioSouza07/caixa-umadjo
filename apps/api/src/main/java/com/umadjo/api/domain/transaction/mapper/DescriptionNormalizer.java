package com.umadjo.api.domain.transaction.mapper;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class DescriptionNormalizer {

    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");

    private DescriptionNormalizer() {
    }

    public static String normalize(String description) {
        if (description == null) {
            return null;
        }
        return WHITESPACE.matcher(description.strip()).replaceAll(" ");
    }

    public static String toSearchKey(String text) {
        if (text == null) {
            return null;
        }
        String decomposed = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return normalize(Normalizer.normalize(MARKS.matcher(decomposed).replaceAll(""), Normalizer.Form.NFC));
    }
}
