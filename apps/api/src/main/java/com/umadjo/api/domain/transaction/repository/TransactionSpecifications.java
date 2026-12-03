package com.umadjo.api.domain.transaction.repository;

import java.time.LocalDate;

import org.springframework.data.jpa.domain.Specification;

import com.umadjo.api.domain.transaction.entity.Transaction;
import com.umadjo.api.domain.transaction.entity.TransactionType;

public final class TransactionSpecifications {

    private static final char ESCAPE = '!';

    private TransactionSpecifications() {
    }

    public static Specification<Transaction> dateBetween(LocalDate start, LocalDate end) {
        return (root, query, cb) -> cb.between(root.get("date"), start, end);
    }

    public static Specification<Transaction> hasType(TransactionType type) {
        return (root, query, cb) -> cb.equal(root.get("type"), type);
    }

    public static Specification<Transaction> matches(String searchKey, Long amountCents) {
        return (root, query, cb) -> {
            var descriptionMatches = cb.like(root.get("descriptionSearch"), "%" + escapeLike(searchKey) + "%", ESCAPE);
            if (amountCents == null) {
                return descriptionMatches;
            }
            return cb.or(descriptionMatches, cb.equal(root.get("amountCents"), amountCents));
        };
    }

    static String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
