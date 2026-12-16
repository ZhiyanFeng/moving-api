package com.lycheetech.movingapi.bid;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TruckTypeRepository extends JpaRepository<TruckType, String> {
}
