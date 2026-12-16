package com.lycheetech.movingapi.lookup.reviewtag;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ReviewTagRepository extends JpaRepository<ReviewTag, Long> {

    List<ReviewTag> findAllByIsActiveTrue();

    List<ReviewTag> findAllByCodeIn(Collection<String> codes);
}
