package com.lycheetech.movingapi.review;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Repository
public interface MoverReviewRepository extends JpaRepository<MoverReview, UUID> {

    boolean existsByMoveId(UUID moveId);

    Page<MoverReview> findByMoverIdAndIsVisibleTrueOrderByCreatedAtDesc(UUID moverId, Pageable pageable);

    long countByMoverIdAndIsVisibleTrue(UUID moverId);

    @Query("SELECT AVG(r.rating) FROM MoverReview r WHERE r.mover.id = :moverId AND r.isVisible = true")
    BigDecimal findAverageRatingByMoverId(@Param("moverId") UUID moverId);

    @Query("SELECT r.rating, COUNT(r) FROM MoverReview r " +
            "WHERE r.mover.id = :moverId AND r.isVisible = true GROUP BY r.rating")
    List<Object[]> countByRatingForMover(@Param("moverId") UUID moverId);

    @Query("SELECT t.code, t.label, COUNT(t) FROM MoverReview r JOIN r.tags t " +
            "WHERE r.mover.id = :moverId AND r.isVisible = true " +
            "GROUP BY t.code, t.label ORDER BY COUNT(t) DESC")
    List<Object[]> findTopTagsForMover(@Param("moverId") UUID moverId, Pageable pageable);
}
