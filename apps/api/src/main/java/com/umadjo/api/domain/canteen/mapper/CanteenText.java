package com.umadjo.api.domain.canteen.mapper;

import java.util.regex.Pattern;

import com.umadjo.api.domain.transaction.mapper.DescriptionNormalizer;

public final class CanteenText {

    private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}]+");

    private CanteenText() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return null;
        }
        return SPACES.matcher(text).replaceAll(" ").strip();
    }

    public static String key(String name) {
        return DescriptionNormalizer.toSearchKey(normalize(name));
    }
}
