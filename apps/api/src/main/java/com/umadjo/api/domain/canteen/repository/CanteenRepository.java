package com.umadjo.api.domain.canteen.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.umadjo.api.domain.canteen.entity.Canteen;
import com.umadjo.api.domain.canteen.entity.FiadoStatus;

public interface CanteenRepository extends JpaRepository<Canteen, UUID> {

    @Query("""
            SELECT c.id AS id, c.name AS name, c.date AS date, c.receivedCents AS receivedCents,
                   COALESCE(SUM(CASE WHEN f.status = :open THEN f.amountCents ELSE 0L END), 0L) AS openFiadosCents,
                   COUNT(CASE WHEN f.status = :open THEN 1 END) AS openCount,
                   COUNT(CASE WHEN f.status <> :open THEN 1 END) AS resolvedCount
            FROM Canteen c LEFT JOIN Fiado f ON f.canteen = c
            WHERE c.date BETWEEN :start AND :end
            GROUP BY c.id, c.name, c.date, c.receivedCents, c.createdAt
            ORDER BY c.date DESC, c.createdAt DESC, c.id
            """)
    List<CanteenTotals> findTotalsBetween(@Param("start") LocalDate start, @Param("end") LocalDate end,
            @Param("open") FiadoStatus open);

    @Query(value = """
            SELECT CAST(COALESCE((SELECT SUM(c.received_cents) FROM canteens c
                                  WHERE c.date BETWEEN :start AND :end), 0) AS BIGINT) AS "receivedCents",
                   CAST(COALESCE((SELECT SUM(f.amount_cents) FROM fiados f JOIN canteens c ON c.id = f.canteen_id
                                  WHERE f.status = 'OPEN' AND c.date BETWEEN :start AND :end), 0) AS BIGINT) AS "openFiadosCents"
            """, nativeQuery = true)
    CanteenYearTotals sumYear(@Param("start") LocalDate start, @Param("end") LocalDate end);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Canteen c SET c.receivedCents = c.receivedCents + :amountCents WHERE c.id = :id")
    int addReceived(@Param("id") UUID id, @Param("amountCents") long amountCents);
}
