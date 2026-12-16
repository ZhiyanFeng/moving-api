package com.lycheetech.movingapi.bid;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CategoryUnitRuleRepository extends JpaRepository<CategoryUnitRule, UUID> {
    Optional<CategoryUnitRule> findByCategoryAndUnitType(ChargeCategory category, ChargeUnit unitType);
}
