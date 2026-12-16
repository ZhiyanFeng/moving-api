package com.lycheetech.movingapi.lookup.geo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubdivisionRepository extends JpaRepository<Subdivision, Long> {
    List<Subdivision> findByCountryId(Long countryId);
    Optional<Subdivision> findByCode(String code);

    @Query("SELECT sd FROM Subdivision sd JOIN FETCH sd.country c "
            + "WHERE sd.isActive = true AND c.isActive = true ORDER BY c.name, sd.name")
    List<Subdivision> findAllActiveWithCountry();
}

