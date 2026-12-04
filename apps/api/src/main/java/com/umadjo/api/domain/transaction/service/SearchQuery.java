package com.umadjo.api.domain.transaction.service;

import java.math.BigDecimal;
import java.util.regex.Pattern;

import com.umadjo.api.domain.transaction.mapper.DescriptionNormalizer;

public record SearchQuery(String searchKey, Long amountCents) {

    static final long MAX_AMOUNT_CENTS = 999_999_999L;

    private static final Pattern BRAZILIAN_AMOUNT = Pattern.compile("(\\d{1,3}(\\.\\d{3})+|\\d+)(,\\d{1,2})?");

    public static SearchQuery parse(String q) {
        if (q == null || q.isBlank()) {
            return null;
        }
        return new SearchQuery(DescriptionNormalizer.toSearchKey(q), parseAmountCents(q.strip()));
    }

    static Long parseAmountCents(String value) {
        if (!BRAZILIAN_AMOUNT.matcher(value).matches()) {
            return null;
        }
        BigDecimal reais = new BigDecimal(value.replace(".", "").replace(',', '.'));
        BigDecimal cents = reais.movePointRight(2);
        if (cents.signum() <= 0 || cents.compareTo(BigDecimal.valueOf(MAX_AMOUNT_CENTS)) > 0) {
            return null;
        }
        return cents.longValueExact();
    }
}
