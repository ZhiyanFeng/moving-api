package com.lycheetech.movingapi.lookup.additionalservice;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Set;

@Repository
public interface AdditionalServiceRepository extends JpaRepository<AdditionalService, Long> {

    // Used by RfqService to resolve the client-supplied codes and detect any
    // that are unknown or inactive in a single round trip.
    List<AdditionalService> findByCodeInAndIsActiveTrue(Collection<String> codes);

    // Single query (no N+1): returns just the subset of the given codes that
    // are mapped to movingServiceId in moving_service_additional_services, so
    // RfqService can reject add-ons that don't apply to the RFQ's chosen
    // moving service without loading each AdditionalService's full
    // movingServices collection one at a time.
    @Query("SELECT a.code FROM AdditionalService a JOIN a.movingServices ms " +
            "WHERE ms.id = :movingServiceId AND a.code IN :codes")
    Set<String> findApplicableCodes(@Param("movingServiceId") Long movingServiceId,
                                     @Param("codes") Collection<String> codes);

    // Lookup endpoint source: one query, eagerly fetching each add-on's
    // applicable moving services (via JOIN FETCH) instead of lazily loading
    // the collection per row - avoids both the N+1 trap and, since this is a
    // small fixed catalog, the unneeded overhead of Pageable/Page here.
    @Query("SELECT DISTINCT a FROM AdditionalService a LEFT JOIN FETCH a.movingServices " +
            "WHERE a.isActive = true ORDER BY a.displayOrder ASC")
    List<AdditionalService> findAllActiveWithMovingServices();
}
