package com.umadjo.api.domain.transaction.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.umadjo.api.domain.transaction.entity.Transaction;

public interface TransactionRepository extends JpaRepository<Transaction, UUID>, JpaSpecificationExecutor<Transaction> {

    @Override
    @EntityGraph(attributePaths = "receipt")
    Page<Transaction> findAll(Specification<Transaction> spec, Pageable pageable);

    @Query(value = """
            SELECT CAST(COALESCE(SUM(CASE WHEN t.type = 'OUT' THEN -t.amount_cents ELSE t.amount_cents END), 0) AS BIGINT)
            FROM transactions t
            """, nativeQuery = true)
    long sumBalance();

    @Query(value = """
            SELECT CAST(COALESCE(SUM(CASE WHEN t.type = 'OUT' THEN -t.amount_cents ELSE t.amount_cents END), 0) AS BIGINT)
            FROM transactions t
            WHERE t.date < :date
            """, nativeQuery = true)
    long sumBalanceBefore(@Param("date") LocalDate date);

    @Query(value = """
            SELECT CAST(EXTRACT(YEAR FROM t.date) AS INTEGER) AS year,
                   CAST(EXTRACT(MONTH FROM t.date) AS INTEGER) AS month,
                   CAST(COALESCE(SUM(CASE WHEN t.type IN ('IN', 'CANTINA') THEN t.amount_cents ELSE 0 END), 0) AS BIGINT) AS "inCents",
                   CAST(COALESCE(SUM(CASE WHEN t.type = 'OUT' THEN t.amount_cents ELSE 0 END), 0) AS BIGINT) AS "outCents",
                   CAST(COALESCE(SUM(CASE WHEN t.type = 'CANTINA' THEN t.amount_cents ELSE 0 END), 0) AS BIGINT) AS "cantinaCents",
                   COUNT(*) AS count
            FROM transactions t
            WHERE t.date BETWEEN :start AND :end
            GROUP BY 1, 2
            ORDER BY 1, 2
            """, nativeQuery = true)
    List<MonthlyTotals> sumByMonth(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query(value = """
            SELECT CAST(EXTRACT(DAY FROM t.date) AS INTEGER) AS day,
                   CAST(COALESCE(SUM(CASE WHEN t.type IN ('IN', 'CANTINA') THEN t.amount_cents ELSE 0 END), 0) AS BIGINT) AS "inCents",
                   CAST(COALESCE(SUM(CASE WHEN t.type = 'OUT' THEN t.amount_cents ELSE 0 END), 0) AS BIGINT) AS "outCents"
            FROM transactions t
            WHERE t.date BETWEEN :start AND :end
            GROUP BY 1
            ORDER BY 1
            """, nativeQuery = true)
    List<DailyTotals> sumByDay(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
