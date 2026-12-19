package com.lycheetech.movingapi.rfq;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface RfqRepository extends JpaRepository<Rfq, UUID> {
    List<Rfq> findByUserId(UUID userId);
    List<Rfq> findByStatusName(String statusName);
    List<Rfq> findByUserIdAndStatusName(UUID userId, String statusName);

    // Bulk-flips every still-OPEN RFQ whose move date has already passed to
    // EXPIRED, in one statement (see RfqExpirationScheduler). Bypasses the
    // entity's @SQLRestriction, so deleted_at is checked explicitly.
    // clearAutomatically/flushAutomatically: a bulk update runs straight
    // against the DB and does not touch Hibernate's persistence context, so
    // without clearing it any Rfq already loaded in this session (or loaded
    // right after, before the flush) would keep showing the stale OPEN
    // status instead of the row this statement just wrote.
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Rfq r SET r.status = :expiredStatus " +
            "WHERE r.status = :openStatus AND r.moveDate < :cutoff AND r.deletedAt IS NULL")
    int expireOpenRfqsWithMoveDateBefore(
            @Param("openStatus") RfqStatus openStatus,
            @Param("expiredStatus") RfqStatus expiredStatus,
            @Param("cutoff") LocalDate cutoff);
}

