package com.lycheetech.movingapi.lookup.geo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MetroAreaCityAliasRepository extends JpaRepository<MetroAreaCityAlias, String> {
    Optional<MetroAreaCityAlias> findByCityName(String cityName);
}
