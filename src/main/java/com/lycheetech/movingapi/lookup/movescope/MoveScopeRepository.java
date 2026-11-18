package com.lycheetech.movingapi.lookup.movescope;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MoveScopeRepository extends JpaRepository<MoveScope, Long> {

    Optional<MoveScope> findBySlug(String slug);

    List<MoveScope> findAllByIsActiveTrueOrderByDisplayOrderAsc();

    List<MoveScope> findAllByMovingServiceIdAndIsActiveTrueOrderByDisplayOrderAsc(Long movingServiceId);
}
