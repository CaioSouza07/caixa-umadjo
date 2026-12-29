package com.umadjo.api.domain.user.mapper;

import java.util.regex.Pattern;

public final class UserNameNormalizer {

    private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}]+");

    private UserNameNormalizer() {
    }

    public static String normalize(String name) {
        if (name == null) {
            return null;
        }
        return SPACES.matcher(name).replaceAll(" ").strip();
    }
}
