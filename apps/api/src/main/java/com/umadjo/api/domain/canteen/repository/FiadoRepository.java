package com.umadjo.api.domain.canteen.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.umadjo.api.domain.canteen.entity.Fiado;
import com.umadjo.api.domain.canteen.entity.FiadoStatus;

import jakarta.persistence.LockModeType;

public interface FiadoRepository extends JpaRepository<Fiado, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Fiado f WHERE f.id = :id")
    Optional<Fiado> findByIdForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Fiado f WHERE f.debtor.id = :debtorId AND f.status = :status ORDER BY f.id")
    List<Fiado> findByDebtorAndStatusForUpdate(@Param("debtorId") UUID debtorId, @Param("status") FiadoStatus status);

    @Query("""
            SELECT f FROM Fiado f JOIN FETCH f.debtor
            WHERE f.canteen.id = :canteenId
            ORDER BY CASE WHEN f.status = :open THEN 0 ELSE 1 END,
                     COALESCE(f.resolvedAt, f.createdAt) DESC, f.createdAt DESC, f.id
            """)
    List<Fiado> findByCanteenForDetail(@Param("canteenId") UUID canteenId, @Param("open") FiadoStatus open);

    @Query("""
            SELECT f FROM Fiado f JOIN FETCH f.canteen c
            WHERE f.debtor.id = :debtorId AND f.status = :open
            ORDER BY c.date DESC, c.createdAt DESC, f.createdAt DESC, f.id
            """)
    List<Fiado> findOpenByDebtor(@Param("debtorId") UUID debtorId, @Param("open") FiadoStatus open);

    @Query("""
            SELECT f.status AS status, SUM(f.amountCents) AS amountCents
            FROM Fiado f
            WHERE f.debtor.id = :debtorId
            GROUP BY f.status
            """)
    List<StatusTotal> sumByStatusForDebtor(@Param("debtorId") UUID debtorId);

    @Query("""
            SELECT COALESCE(SUM(f.amountCents), 0L) AS totalOpenCents, COUNT(DISTINCT f.debtor.id) AS debtorsCount
            FROM Fiado f
            WHERE f.status = :open
            """)
    OpenFiadosTotals sumOpen(@Param("open") FiadoStatus open);
}
