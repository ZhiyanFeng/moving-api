package com.lycheetech.movingapi.lookup.geo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MetroAreaRepository extends JpaRepository<MetroArea, Long> {
    List<MetroArea> findBySubdivisionId(Long subdivisionId);
    Optional<MetroArea> findByName(String name);

    @Query("SELECT m FROM MetroArea m JOIN FETCH m.subdivision sd "
            + "WHERE m.isActive = true AND sd.isActive = true ORDER BY sd.name, m.name")
    List<MetroArea> findAllActiveWithSubdivision();
}

