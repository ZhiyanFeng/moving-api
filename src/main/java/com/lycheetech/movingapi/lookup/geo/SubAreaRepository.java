package com.lycheetech.movingapi.lookup.geo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubAreaRepository extends JpaRepository<SubArea, Long> {
    List<SubArea> findByMetroAreaId(Long metroAreaId);
    Optional<SubArea> findByName(String name);

    @Query("SELECT s FROM SubArea s JOIN FETCH s.metroArea m "
            + "WHERE s.isActive = true AND m.isActive = true ORDER BY m.name, s.name")
    List<SubArea> findAllActiveWithMetroArea();

    @Query("SELECT s FROM SubArea s JOIN FETCH s.metroArea m "
            + "WHERE s.isActive = true AND m.isActive = true AND m.id = :metroAreaId ORDER BY s.name")
    List<SubArea> findActiveByMetroAreaIdWithMetroArea(@Param("metroAreaId") Long metroAreaId);
}

