package com.lycheetech.movingapi.mover;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MoverServiceAreaRepository extends JpaRepository<MoverServiceArea, MoverServiceAreaId> {

    // Rolls a mover's sub-area-level coverage up to metro area, so an RFQ's
    // resolved origin_metro_area_id can be matched against every mover that
    // services any sub-area within that metro (see RfqNotificationListener).
    @Query("SELECT DISTINCT msa.mover.id FROM MoverServiceArea msa "
            + "WHERE msa.subArea.metroArea.id = :metroAreaId")
    List<UUID> findMoverIdsByMetroAreaId(@Param("metroAreaId") Long metroAreaId);
}
