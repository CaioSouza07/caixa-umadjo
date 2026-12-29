package com.umadjo.api.domain.canteen.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.umadjo.api.domain.canteen.entity.Debtor;
import com.umadjo.api.domain.canteen.entity.FiadoStatus;

public interface DebtorRepository extends JpaRepository<Debtor, UUID> {

    Optional<Debtor> findByNameKey(String nameKey);

    @Modifying
    @Query(value = """
            INSERT INTO debtors (id, name, name_key, created_at)
            VALUES (:id, :name, :nameKey, :createdAt)
            ON CONFLICT (name_key) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id, @Param("name") String name, @Param("nameKey") String nameKey,
            @Param("createdAt") Instant createdAt);

    @Query("""
            SELECT d.id AS id, d.name AS name, SUM(f.amountCents) AS openCents, COUNT(f) AS openCount,
                   COUNT(DISTINCT f.canteen.id) AS canteenCount
            FROM Fiado f JOIN f.debtor d
            WHERE f.status = :open
            GROUP BY d.id, d.name, d.nameKey
            ORDER BY SUM(f.amountCents) DESC, d.nameKey, d.id
            """)
    List<DebtorOpenTotals> findOpenTotals(@Param("open") FiadoStatus open, Pageable pageable);

    @Query("""
            SELECT d.id AS id, d.name AS name, COALESCE(SUM(f.amountCents), 0L) AS openCents
            FROM Debtor d LEFT JOIN Fiado f ON f.debtor = d AND f.status = :open
            WHERE d.nameKey LIKE :pattern ESCAPE '!'
            GROUP BY d.id, d.name, d.nameKey
            ORDER BY COALESCE(SUM(f.amountCents), 0L) DESC, d.nameKey, d.id
            """)
    List<DebtorSuggestion> findSuggestions(@Param("pattern") String pattern, @Param("open") FiadoStatus open,
            Pageable pageable);
}
